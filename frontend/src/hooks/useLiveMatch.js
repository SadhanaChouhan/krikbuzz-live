
import { useCallback, useEffect, useRef, useState } from "react";
import websocketService from "../services/websocketService";

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

export default function useLiveMatch(matchKey = "demo") {
  const [balls, setBalls] = useState([]);
  const [scoreboard, setScoreboard] = useState(null);
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState(null);

  const lastSeqRef = useRef(0);

  const mergeBalls = useCallback((incomingBalls) => {
    setBalls((previous) => {
      const ballMap = new Map(
        previous.map((ball) => [ball.seq, ball])
      );

      incomingBalls.forEach((ball) => {
        ballMap.set(ball.seq, ball);
      });

      const merged = Array.from(ballMap.values()).sort(
        (a, b) => a.seq - b.seq
      );

      lastSeqRef.current = merged.reduce(
        (maxSeq, ball) => Math.max(maxSeq, ball.seq),
        0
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
    setBalls([]);
    setScoreboard(null);
    setError(null);
    setConnected(false);

    async function loadInitialData() {
      await Promise.all([
        fetchMissedBalls(),
        fetchScoreboard(),
      ]);
    }

    loadInitialData();

    websocketService.connect(async () => {
      if (cancelled) return;

      setConnected(true);
      setError(null);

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

      // Recover deliveries missed while disconnected.
      await fetchMissedBalls();
      await fetchScoreboard();
    }, () => {
      if (!cancelled) {
        setConnected(false);
      }
    });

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
    error,
  };
}
