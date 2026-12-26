import { useCallback, useEffect, useRef, useState } from "react";
import websocketService from "../services/websocketService";
import notificationService from "../services/notificationService";

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

function getCacheKey(matchKey) {
  return `krikbuzz_offline_cache_${matchKey}`;
}

function readOfflineCache(matchKey) {
  try {
    const raw = localStorage.getItem(getCacheKey(matchKey));
    if (!raw) return null;
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

function writeOfflineCache(matchKey, data) {
  try {
    localStorage.setItem(
      getCacheKey(matchKey),
      JSON.stringify({
        ...data,
        cachedAt: new Date().toISOString(),
      })
    );
  } catch {
    // Ignore storage quota errors
  }
}

export default function useLiveMatch(matchKey = "demo") {
  const initialCache = readOfflineCache(matchKey);

  const [balls, setBalls] = useState(() => initialCache?.balls ?? []);
  const [scoreboard, setScoreboard] = useState(
    () => initialCache?.scoreboard ?? null
  );
  const [summaries, setSummaries] = useState(
    () => initialCache?.summaries ?? []
  );
  const [cachedAt, setCachedAt] = useState(() => initialCache?.cachedAt ?? null);
  const [connected, setConnected] = useState(false);
  const [isOffline, setIsOffline] = useState(
    () => typeof navigator !== "undefined" && !navigator.onLine
  );
  const [loading, setLoading] = useState(() => !initialCache?.scoreboard);
  const [error, setError] = useState(null);

  const initialMaxSeq = (initialCache?.balls ?? []).reduce(
    (maxSeq, ball) => Math.max(maxSeq, ball?.seq ?? 0),
    0
  );
  const lastSeqRef = useRef(initialMaxSeq);
  const initialLoadCompleteRef = useRef(false);
  const lastNotifiedWicketSeqRef = useRef(initialMaxSeq);

  const mergeBalls = useCallback((incomingBalls) => {
    if (!Array.isArray(incomingBalls) || incomingBalls.length === 0) {
      return;
    }

    setBalls((previous) => {
      const ballMap = new Map(previous.map((ball) => [ball.seq, ball]));

      incomingBalls.forEach((ball) => {
        if (ball && typeof ball.seq === "number") {
          ballMap.set(ball.seq, ball);
        }
      });

      const merged = Array.from(ballMap.values()).sort((a, b) => a.seq - b.seq);

      lastSeqRef.current = merged.reduce(
        (maxSeq, ball) => Math.max(maxSeq, ball.seq),
        lastSeqRef.current
      );

      return merged;
    });
  }, []);

  const updateBallCommentary = useCallback((seq, commentary) => {
    if (typeof seq !== "number" || !commentary) return;

    setBalls((previous) =>
      previous.map((ball) =>
        ball.seq === seq ? { ...ball, commentary } : ball
      )
    );
  }, []);

  const mergeSummary = useCallback((summary) => {
    if (!summary?.innings) return;

    setSummaries((previous) => {
      const filtered = previous.filter(
        (item) =>
          !(
            item.cycleNumber === summary.cycleNumber &&
            item.innings === summary.innings
          )
      );
      return [...filtered, summary].sort((a, b) => a.innings - b.innings);
    });
  }, []);

  // Persist scorecard, recent balls, and summaries for offline PWA mode
  useEffect(() => {
    if (!scoreboard && balls.length === 0) return;

    writeOfflineCache(matchKey, {
      scoreboard,
      balls: balls.slice(-50),
      summaries,
    });
  }, [matchKey, scoreboard, balls, summaries]);

  // Track browser online/offline state
  useEffect(() => {
    const handleOnline = () => setIsOffline(false);
    const handleOffline = () => {
      setIsOffline(true);
      setConnected(false);
    };

    window.addEventListener("online", handleOnline);
    window.addEventListener("offline", handleOffline);

    return () => {
      window.removeEventListener("online", handleOnline);
      window.removeEventListener("offline", handleOffline);
    };
  }, []);

  const fetchInitialData = useCallback(async () => {
    try {
      const [ballsRes, scoreboardRes, summariesRes] = await Promise.all([
        fetch(`${API_BASE_URL}/matches/${matchKey}/balls?since=${lastSeqRef.current}`),
        fetch(`${API_BASE_URL}/matches/${matchKey}/scoreboard`),
        fetch(`${API_BASE_URL}/matches/${matchKey}/summaries`),
      ]);

      if (ballsRes.ok) {
        const ballsData = await ballsRes.json();
        const incoming = ballsData.balls ?? [];
        mergeBalls(incoming);
        const maxSeq = incoming.reduce(
          (max, b) => Math.max(max, b?.seq ?? 0),
          lastSeqRef.current
        );
        lastNotifiedWicketSeqRef.current = Math.max(
          lastNotifiedWicketSeqRef.current,
          maxSeq
        );
      }

      if (scoreboardRes.ok) {
        const scoreboardData = await scoreboardRes.json();
        setScoreboard(scoreboardData);
        setCachedAt(new Date().toISOString());
      }

      if (summariesRes.ok) {
        const summariesData = await summariesRes.json();
        if (Array.isArray(summariesData)) {
          setSummaries(summariesData);
        }
      }

      setError(null);
    } catch (err) {
      if (navigator.onLine) {
        setError(err.message || "Unable to load live match data");
      }
    }
  }, [matchKey, mergeBalls]);

  useEffect(() => {
    let cancelled = false;
    initialLoadCompleteRef.current = false;

    async function init() {
      await fetchInitialData();
      if (!cancelled) {
        initialLoadCompleteRef.current = true;
        setLoading(false);
      }

      if (cancelled) return;

      websocketService.connect({
        matchKey,
        getSince: () => lastSeqRef.current,
        onConnected: () => {
          if (!cancelled) {
            setConnected(true);
            setIsOffline(false);
            setError(null);
          }
        },
        onDisconnected: () => {
          if (!cancelled) {
            setConnected(false);
          }
        },
        onError: () => {
          if (!cancelled) {
            setConnected(false);
          }
        },
      });
    }

    const unsubBall = websocketService.onMessage("ball", (ball) => {
      if (!cancelled) {
        mergeBalls([ball]);

        if (
          initialLoadCompleteRef.current &&
          ball?.wicket &&
          typeof ball.seq === "number" &&
          ball.seq > lastNotifiedWicketSeqRef.current
        ) {
          lastNotifiedWicketSeqRef.current = ball.seq;
          notificationService.notifyWicket(ball);
        }
      }
    });

    const unsubCommentary = websocketService.onMessage("commentary", (msg) => {
      if (!cancelled) {
        updateBallCommentary(msg.seq, msg.commentary);
      }
    });

    const unsubScoreboard = websocketService.onMessage("scoreboard", (msg) => {
      if (!cancelled && msg?.data) {
        setScoreboard(msg.data);
        setCachedAt(new Date().toISOString());
      }
    });

    const unsubSummary = websocketService.onMessage("innings_summary", (msg) => {
      if (!cancelled) {
        mergeSummary(msg);
      }
    });

    init();

    return () => {
      cancelled = true;
      unsubBall();
      unsubCommentary();
      unsubScoreboard();
      unsubSummary();
      websocketService.disconnect();
    };
  }, [matchKey, fetchInitialData, mergeBalls, updateBallCommentary, mergeSummary]);

  return {
    balls,
    scoreboard,
    summaries,
    connected,
    isOffline,
    cachedAt,
    loading,
    error,
  };
}
