import { useEffect, useState } from "react";
import { useAuth } from "../../context/AuthContext";
import predictionService from "../../services/predictionService";

export default function Leaderboard({ matchKey = "demo", refreshTrigger = 0 }) {
  const { user, isAuthenticated } = useAuth();

  const [players, setPlayers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!isAuthenticated) {
      return undefined;
    }

    let cancelled = false;

    const loadLeaderboard = async () => {
      try {
        const data = await predictionService.getLeaderboard(matchKey);
        if (!cancelled) {
          setPlayers(Array.isArray(data) ? data : []);
          setError("");
        }
      } catch (err) {
        if (!cancelled) {
          setError(err.message || "Unable to load leaderboard");
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadLeaderboard();

    const interval = setInterval(loadLeaderboard, 5000);

    return () => {
      cancelled = true;
      clearInterval(interval);
    };
  }, [matchKey, isAuthenticated, refreshTrigger]);

  return (
    <section className="leaderboard-card">
      <div className="section-heading">
        <h3>🏆 Prediction Leaderboard</h3>
        <span className="live-badge">LIVE</span>
      </div>

      {loading ? (
        <p className="empty">Loading leaderboard...</p>
      ) : error ? (
        <p className="alert alert-error" role="alert">
          {error}
        </p>
      ) : players.length === 0 ? (
        <p className="empty">
          No predictions in the current match cycle yet. Be the first!
        </p>
      ) : (
        <div className="leaderboard-table">
          <div className="leaderboard-row leaderboard-header">
            <span>Rank</span>
            <span>Fan</span>
            <span className="num-col">Points</span>
            <span className="num-col">Exact</span>
          </div>

          {players.map((player, index) => {
            const isCurrentUser =
              user?.name &&
              player.name?.toLowerCase() === user.name.toLowerCase();

            return (
              <div
                className={`leaderboard-row ${
                  isCurrentUser ? "current-user" : ""
                }`}
                key={`${player.name}-${index}`}
              >
                <strong className="rank-pill">#{player.rank}</strong>
                <span className="fan-name">
                  {player.name}
                  {isCurrentUser && <em className="you-tag">You</em>}
                </span>
                <strong className="num-col">{player.totalPoints}</strong>
                <span className="num-col">{player.correctPredictions}</span>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}