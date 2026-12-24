
import { useCallback, useEffect, useRef, useState } from "react";
import websocketService from "../services/websocketService";

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

export default function useLiveMatch(matchKey = "demo") {
  const [balls, setBalls] = useState([]);
  const [scoreboard, setScoreboard] = useState(null);
  const [connected, setConnected] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const lastSeqRef = useRef(0);

  const mergeBalls = useCallback((incomingBalls) => {
    if (!Array.isArray(incomingBalls) || incomingBalls.length === 0) {
      return;
    }

    setBalls((previous) => {
      const ballMap = new Map(
        previous.map((ball) => [ball.seq, ball])
      );

      incomingBalls.forEach((ball) => {
        if (ball && typeof ball.seq === "number") {
          ballMap.set(ball.seq, ball);
        }
      });

      const merged = Array.from(ballMap.values()).sort(
        (a, b) => a.seq - b.seq
      );

      lastSeqRef.current = merged.reduce(
        (maxSeq, ball) => Math.max(maxSeq, ball.seq),
        lastSeqRef.current
      );

      return merged;
    });
  }, []);

  const fetchMissedBalls = useCallback(async () => {
    try {
      const response = await fetch(
        `${API_BASE_URL}/matches/${matchKey}/balls?since=${lastSeqRef.current}`
      );

      if (!response.ok) {
        throw new Error(`Balls API failed: ${response.status}`);
      }

      const data = await response.json();
      mergeBalls(data.balls ?? []);
      setError(null);
    } catch (err) {
      setError(err.message);
    }
  }, [matchKey, mergeBalls]);

  const fetchScoreboard = useCallback(async () => {
    try {
      const response = await fetch(
        `${API_BASE_URL}/matches/${matchKey}/scoreboard`
      );

      if (!response.ok) {
        throw new Error(`Scoreboard API failed: ${response.status}`);
      }

      const data = await response.json();
      setScoreboard(data);
    } catch (err) {
      setError(err.message);
    }
  }, [matchKey]);

  useEffect(() => {
    let ballSubscription;
    let scoreboardSubscription;
    let cancelled = false;

    lastSeqRef.current = 0;

    async function loadInitialData() {
      await Promise.all([
        fetchMissedBalls(),
        fetchScoreboard(),
      ]);

      if (!cancelled) {
        setLoading(false);
      }
    }

    loadInitialData();

    websocketService.connect(
      async () => {
        if (cancelled) return;

        setConnected(true);
        setError(null);

        // Clean up any previous subscriptions on reconnect.
        ballSubscription?.unsubscribe();
        scoreboardSubscription?.unsubscribe();

        // Subscribe first to avoid missing events during replay.
        ballSubscription = websocketService.subscribe(
          `/topic/matches/${matchKey}/balls`,
          (newBall) => {
            mergeBalls([newBall]);
          }
        );

        scoreboardSubscription = websocketService.subscribe(
          `/topic/matches/${matchKey}/scoreboard`,
          (newScoreboard) => {
            setScoreboard(newScoreboard);
          }
        );

        // Recover deliveries missed while disconnected using last received sequence.
        await fetchMissedBalls();
        await fetchScoreboard();
      },
      () => {
        if (!cancelled) {
          setConnected(false);
        }
      },
      () => {
        if (!cancelled) {
          setConnected(false);
        }
      }
    );

    return () => {
      cancelled = true;
      ballSubscription?.unsubscribe();
      scoreboardSubscription?.unsubscribe();
      websocketService.disconnect();
    };
  }, [
    matchKey,
    mergeBalls,
    fetchMissedBalls,
    fetchScoreboard,
  ]);

  return {
    balls,
    scoreboard,
    connected,
    loading,
    error,
  };
}
