
import useLiveMatch from "./hooks/useLiveMatch";
import "./App.css";

function App() {
  const { balls, scoreboard, connected, error } = useLiveMatch("demo");

  const recentBalls = [...balls].slice(-12).reverse();

  return (
    <main className="app">
      <header className="navbar">
        <h1>🏏 Krikbuzz<span>Live</span></h1>
        <div className="connection">
          <span className={connected ? "dot online" : "dot"} />
          {connected ? "LIVE CONNECTION" : "CONNECTING..."}
        </div>
      </header>

      <section className="hero">
        <p className="eyebrow">INTERNATIONAL T20</p>
        <h2>India <span>VS</span> Australia</h2>
        <p className="match-status">● LIVE MATCH</p>
      </section>

      <section className="score-card">
        <div className="score-heading">
          <div>
            <p className="muted">CURRENT INNINGS</p>
            <h3>
              {scoreboard?.innings === 2 ? "Australia" : "India"}
            </h3>
          </div>
          <span className="live-badge">LIVE</span>
        </div>

        <div className="score">
          {scoreboard
            ? `${scoreboard.runs}/${scoreboard.wickets}`
            : "--/--"}
        </div>

        <p className="overs">
          Overs: {scoreboard?.overs ?? "0.0"} 
        </p>

        <div className="stats">
          <div>
            <span>Run Rate</span>
            <strong>{scoreboard?.runRate ?? "0.00"}</strong>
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
      </section>

      <section className="commentary">
        <div className="section-heading">
          <h3>Ball-by-ball Commentary</h3>
          <span>{balls.length} deliveries</span>
        </div>

        {error && <p className="error">{error}</p>}

        {recentBalls.length === 0 ? (
          <p className="empty">Waiting for the next delivery...</p>
        ) : (
          recentBalls.map((ball) => (
            <article className="ball-item" key={ball.seq}>
              <div className="ball-number">
                {ball.overNumber}.{ball.ballNumber}
              </div>
              <div className="ball-details">
                <strong>
                  {ball.wicket ? "WICKET!" : `${ball.runs} RUNS`}
                </strong>
                <p>{ball.commentary}</p>
              </div>
              <span className="runs">
                {ball.wicket ? "W" : ball.runs}
              </span>
            </article>
          ))
        )}
      </section>

      <footer>
        <p>KRikbuzz Live · Experience every ball</p>
      </footer>
    </main>
  );
}

export default App;
