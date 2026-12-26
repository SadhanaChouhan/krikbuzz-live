import { useState } from "react";
import useLiveMatch from "./hooks/useLiveMatch";
import { useAuth } from "./context/AuthContext";
import askService from "./services/askService";
import notificationService from "./services/notificationService";

import Login from "./components/auth/Login";
import Register from "./components/auth/Register";
import PredictionCard from "./components/predictions/PredictionCard";
import Leaderboard from "./components/predictions/Leaderboard";
import ChatPanel from "./components/chat/ChatPanel";
import AskMatchPanel from "./components/ask/AskMatchPanel";

import "./App.css";

function getBallBadgeClass(ball) {
  if (ball.wicket) return "runs wicket";
  if (ball.runs === 6) return "runs six";
  if (ball.runs === 4) return "runs four";
  if (ball.runs === 0) return "runs dot-ball";
  return "runs";
}

function App() {
  const {
    balls,
    scoreboard,
    summaries,
    connected,
    isOffline,
    cachedAt,
    loading,
    error,
  } = useLiveMatch("demo");
  const { user, isAuthenticated, login, logout } = useAuth();

  const [authMode, setAuthMode] = useState("login");
  const [leaderboardRefresh, setLeaderboardRefresh] = useState(0);
  const [simulating, setSimulating] = useState(false);
  const [simError, setSimError] = useState("");
  const [wicketAlertsOn, setWicketAlertsOn] = useState(() =>
    notificationService.isEnabled()
  );
  const [alertNotice, setAlertNotice] = useState("");

  const recentBalls = [...balls].slice(-12).reverse();

  const handleToggleWicketAlerts = async () => {
    setAlertNotice("");
    if (wicketAlertsOn) {
      notificationService.disable();
      setWicketAlertsOn(false);
      return;
    }

    try {
      await notificationService.enable();
      setWicketAlertsOn(true);
    } catch (err) {
      setAlertNotice(err.message || "Unable to enable wicket notifications");
    }
  };

  const handleAdminSimulate = async () => {
    setSimulating(true);
    setSimError("");
    try {
      await askService.simulateBall("demo");
    } catch (err) {
      setSimError(err.message || "Unable to simulate ball");
    } finally {
      setSimulating(false);
    }
  };

  if (!isAuthenticated) {
    return (
      <main className="app">
        <header className="navbar">
          <h1>
            🏏 Krikbuzz<span>Live</span>
          </h1>
        </header>

        <section className="auth-section">
          {authMode === "login" ? (
            <>
              <Login />
              <p className="auth-switch">
                New to Krikbuzz?{" "}
                <button type="button" onClick={() => setAuthMode("register")}>
                  Create Account
                </button>
              </p>
            </>
          ) : (
            <>
              <Register onLogin={login} />
              <p className="auth-switch">
                Already registered?{" "}
                <button type="button" onClick={() => setAuthMode("login")}>
                  Login
                </button>
              </p>
            </>
          )}
        </section>
      </main>
    );
  }

  return (
    <div className="app">
      <a className="skip-link" href="#main-content">
        Skip to match centre
      </a>

      <header className="navbar">
        <h1>
          🏏 Krikbuzz<span>Live</span>
        </h1>

        <div className="connection" role="status" aria-live="polite">
          <span className={connected ? "dot online" : "dot"} aria-hidden="true" />
          <span>
            {isOffline
              ? "OFFLINE (CACHED)"
              : connected
                ? "LIVE CONNECTION"
                : "RECONNECTING..."}
          </span>
        </div>

        <div className="user-menu">
          {notificationService.isSupported() && (
            <button
              type="button"
              className={`alert-toggle-btn ${wicketAlertsOn ? "enabled" : ""}`}
              onClick={handleToggleWicketAlerts}
              aria-pressed={wicketAlertsOn}
              title="Toggle push notifications for wickets"
            >
              {wicketAlertsOn ? "🔔 Wickets On" : "🔕 Wicket Alerts"}
            </button>
          )}
          <span className="user-name">{user?.name}</span>
          {user?.role && <span className="role-badge">{user.role}</span>}
          <button type="button" onClick={logout}>
            Logout
          </button>
        </div>
      </header>

      {isOffline && (
        <div className="offline-banner" role="status" aria-live="polite">
          You are offline — showing the last cached scorecard
          {cachedAt
            ? ` (updated ${new Date(cachedAt).toLocaleTimeString([], {
                hour: "2-digit",
                minute: "2-digit",
              })})`
            : ""}
          .
        </div>
      )}

      {alertNotice && (
        <div className="notice-wrapper">
          <p className="alert alert-error" role="alert">
            {alertNotice}
          </p>
        </div>
      )}

      <main id="main-content">
        <section className="hero">
          <p className="eyebrow">INTERNATIONAL T20</p>
          <h2>
            India <span>VS</span> Australia
          </h2>
          <p className="match-status">● LIVE MATCH</p>

          {user?.role === "ADMIN" && (
            <div className="admin-controls">
              <button
                type="button"
                className="admin-sim-btn"
                onClick={handleAdminSimulate}
                disabled={simulating}
              >
                {simulating ? "Simulating..." : "Admin: Simulate Next Ball"}
              </button>
              {simError && (
                <p className="alert alert-error" role="alert">
                  {simError}
                </p>
              )}
            </div>
          )}
        </section>

        <section className="score-card" aria-live="polite" aria-label="Live scoreboard">
          <div className="score-heading">
            <div>
              <p className="muted">INNINGS {scoreboard?.innings ?? 1}</p>
              <h3>{scoreboard?.innings === 2 ? "Australia" : "India"}</h3>
            </div>
            <span className="live-badge">LIVE</span>
          </div>

          {loading && !scoreboard ? (
            <p className="empty">Loading live scoreboard...</p>
          ) : (
            <>
              <div className="score">
                {scoreboard
                  ? `${scoreboard.runs}/${scoreboard.wickets}`
                  : "--/--"}
              </div>

              <p className="overs">Overs: {scoreboard?.overs ?? "0.0"}</p>

              <div className="stats">
                <div>
                  <span>Run Rate</span>
                  <strong>
                    {scoreboard?.runRate != null
                      ? Number(scoreboard.runRate).toFixed(2)
                      : "0.00"}
                  </strong>
                </div>
                <div>
                  <span>Overs</span>
                  <strong>{scoreboard?.overs ?? "0.0"}</strong>
                </div>
                <div>
                  <span>Wickets</span>
                  <strong>{scoreboard?.wickets ?? 0}</strong>
                </div>
              </div>
            </>
          )}
        </section>

        {summaries.length > 0 && (
          <section className="innings-summaries" aria-label="AI Innings Summaries">
            {summaries.map((item) => (
              <article
                className="summary-card"
                key={`${item.cycleNumber}-${item.innings}`}
              >
                <div className="section-heading">
                  <h3>Innings {item.innings} AI Summary</h3>
                  <span className="prediction-badge">
                    {item.totalRuns}/{item.wickets} ({item.overs} ov)
                  </span>
                </div>
                <p className="summary-text">{item.summary}</p>
                <ul className="summary-highlights">
                  {(item.highlights || []).map((highlight, idx) => (
                    <li key={idx}>{highlight}</li>
                  ))}
                </ul>
              </article>
            ))}
          </section>
        )}

        <div className="match-panels">
          <PredictionCard
            matchKey="demo"
            balls={balls}
            onPredictionSubmitted={() =>
              setLeaderboardRefresh((count) => count + 1)
            }
          />

          <Leaderboard matchKey="demo" refreshTrigger={leaderboardRefresh} />
        </div>

        <div className="match-panels">
          <ChatPanel matchKey="demo" />
          <AskMatchPanel matchKey="demo" />
        </div>

        <section className="commentary" aria-label="Ball-by-ball commentary">
          <div className="section-heading">
            <h3>Ball-by-ball Commentary</h3>
            <span>{balls.length} deliveries</span>
          </div>

          {error && (
            <p className="alert alert-error" role="alert">
              {error}
            </p>
          )}

          {loading && recentBalls.length === 0 ? (
            <p className="empty">Loading live commentary...</p>
          ) : recentBalls.length === 0 ? (
            <p className="empty">Waiting for the next delivery...</p>
          ) : (
            recentBalls.map((ball) => (
              <article className="ball-item" key={ball.seq}>
                <div className="ball-number">
                  {ball.overNumber}.{ball.ballNumber}
                </div>
                <div className="ball-details">
                  <strong>
                    {ball.wicket
                      ? "WICKET!"
                      : ball.runs === 1
                        ? "1 RUN"
                        : `${ball.runs} RUNS`}
                    {ball.batter && ball.bowler
                      ? ` · ${ball.batter} vs ${ball.bowler}`
                      : ""}
                  </strong>
                  <p>{ball.commentary}</p>
                </div>
                <span className={getBallBadgeClass(ball)}>
                  {ball.wicket ? "W" : ball.runs}
                </span>
              </article>
            ))
          )}
        </section>
      </main>

      <footer>
        <p>Krikbuzz Live · Experience every ball</p>
      </footer>
    </div>
  );
}

export default App;
