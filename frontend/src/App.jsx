import { useState } from "react";
import useLiveMatch from "./hooks/useLiveMatch";
import { useAuth } from "./context/AuthContext";

import Login from "./components/auth/Login";
import Register from "./components/auth/Register";
import PredictionCard from "./components/predictions/PredictionCard";
import Leaderboard from "./components/predictions/Leaderboard";
import ChatPanel from "./components/chat/ChatPanel";

import "./App.css";

function getBallBadgeClass(ball) {
  if (ball.wicket) return "runs wicket";
  if (ball.runs === 6) return "runs six";
  if (ball.runs === 4) return "runs four";
  if (ball.runs === 0) return "runs dot-ball";
  return "runs";
}

function App() {
  const { balls, scoreboard, connected, loading, error } = useLiveMatch("demo");
  const { user, isAuthenticated, login, logout } = useAuth();

  const [authMode, setAuthMode] = useState("login");
  const [leaderboardRefresh, setLeaderboardRefresh] = useState(0);

  const recentBalls = [...balls].slice(-12).reverse();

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
    <main className="app">
      <header className="navbar">
        <h1>
          🏏 Krikbuzz<span>Live</span>
        </h1>

        <div className="connection">
          <span className={connected ? "dot online" : "dot"} />
          <span>{connected ? "LIVE CONNECTION" : "RECONNECTING..."}</span>
        </div>

        <div className="user-menu">
          <span className="user-name">{user?.name}</span>
          {user?.role && <span className="role-badge">{user.role}</span>}
          <button type="button" onClick={logout}>
            Logout
          </button>
        </div>
      </header>

      <section className="hero">
        <p className="eyebrow">INTERNATIONAL T20</p>
        <h2>
          India <span>VS</span> Australia
        </h2>
        <p className="match-status">● LIVE MATCH</p>
      </section>

      <section className="score-card">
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

      <ChatPanel matchKey="demo" />
      <section className="commentary">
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

      <footer>
        <p>Krikbuzz Live · Experience every ball</p>
      </footer>
    </main>
  );
}

export default App;
