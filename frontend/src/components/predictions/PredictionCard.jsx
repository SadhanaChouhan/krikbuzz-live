import { useMemo, useState } from "react";
import { useAuth } from "../../context/AuthContext";
import predictionService from "../../services/predictionService";

const BUCKETS = ["0-5", "6-10", "11+"];

export default function PredictionCard({
  matchKey = "demo",
  balls = [],
  totalOvers = 20,
  onPredictionSubmitted,
}) {
  const { user, isAuthenticated } = useAuth();

  const [formState, setFormState] = useState({
    overKey: "",
    bucket: "",
    submittedBucket: "",
    message: "",
    error: "",
  });
  const [loading, setLoading] = useState(false);

  const upcoming = useMemo(() => {
    if (!balls.length) {
      return { cycle: 1, innings: 1, over: 1, available: true };
    }

    const latestCycle = Math.max(
      ...balls.map((ball) => ball.cycleNumber ?? 1)
    );

    const cycleBalls = balls.filter(
      (ball) => (ball.cycleNumber ?? 1) === latestCycle
    );

    const lastBall = cycleBalls.reduce(
      (latest, ball) => (!latest || ball.seq > latest.seq ? ball : latest),
      null
    );

    if (!lastBall) {
      return { cycle: latestCycle, innings: 1, over: 1, available: true };
    }

    const inningsWickets = cycleBalls.filter(
      (ball) =>
        ball.innings === lastBall.innings &&
        Boolean(ball.wicket)
    ).length;

    if (lastBall.innings === 2) {
      const firstInningsRuns = cycleBalls
        .filter((ball) => ball.innings === 1)
        .reduce((sum, ball) => sum + (ball.totalRuns ?? ball.runs ?? 0), 0);
      const secondInningsRuns = cycleBalls
        .filter((ball) => ball.innings === 2)
        .reduce((sum, ball) => sum + (ball.totalRuns ?? ball.runs ?? 0), 0);

      if (secondInningsRuns > firstInningsRuns) {
        return { cycle: latestCycle, innings: null, over: null, available: false };
      }
    }

    if (
      inningsWickets >= 10 ||
      lastBall.overNumber >= totalOvers
    ) {
      if (lastBall.innings === 1) {
        return { cycle: latestCycle, innings: 2, over: 1, available: true };
      }

      return { cycle: latestCycle, innings: null, over: null, available: false };
    }

    return {
      cycle: latestCycle,
      innings: lastBall.innings,
      over: lastBall.overNumber + 1,
      available: true,
    };
  }, [balls, totalOvers]);

  const currentOverKey = `${upcoming.cycle}-${upcoming.innings}-${upcoming.over}`;
  const isCurrentOver = formState.overKey === currentOverKey;
  const bucket = isCurrentOver ? formState.bucket : "";
  const submittedBucket = isCurrentOver ? formState.submittedBucket : "";
  const message = isCurrentOver ? formState.message : "";
  const error = isCurrentOver ? formState.error : "";

  const handleSubmit = async () => {
    if (!bucket || !upcoming.available || submittedBucket) return;

    setLoading(true);
    setFormState({
      overKey: currentOverKey,
      bucket,
      submittedBucket: "",
      message: "",
      error: "",
    });

    try {
      await predictionService.submitPrediction(matchKey, {
        innings: upcoming.innings,
        over: upcoming.over,
        bucket,
      });

      setFormState({
        overKey: currentOverKey,
        bucket: "",
        submittedBucket: bucket,
        message: `Locked in "${bucket}" runs for Innings ${upcoming.innings}, Over ${upcoming.over}!`,
        error: "",
      });
      onPredictionSubmitted?.();
    } catch (err) {
      setFormState({
        overKey: currentOverKey,
        bucket,
        submittedBucket: "",
        message: "",
        error: err.message || "Unable to submit prediction",
      });
    } finally {
      setLoading(false);
    }
  };

  if (!isAuthenticated) {
    return (
      <section className="prediction-card">
        <div className="section-heading">
          <h3>Predict Next Over</h3>
          <span className="prediction-badge">FAN GAME</span>
        </div>
        <p className="empty">Please login to participate in predictions.</p>
      </section>
    );
  }

  if (user?.role && user.role !== "FAN") {
    return (
      <section className="prediction-card">
        <div className="section-heading">
          <h3>Predict Next Over</h3>
          <span className="prediction-badge">{user.role}</span>
        </div>
        <p className="empty">
          Predictions are available for FAN accounts only.
        </p>
      </section>
    );
  }

  if (!upcoming.available) {
    return (
      <section className="prediction-card">
        <div className="section-heading">
          <h3>Predict Next Over</h3>
          <span className="prediction-badge">COMPLETED</span>
        </div>
        <p className="empty">
          Current match cycle has finished. Waiting for the next match cycle to start...
        </p>
      </section>
    );
  }

  return (
    <section className="prediction-card">
      <div className="section-heading">
        <h3>Predict Next Over</h3>
        <span className="prediction-badge">OPEN</span>
      </div>

      <p className="prediction-subtitle">
        {user?.name ? `Hi ${user.name}, ` : ""}
        pick the run bucket before Over {upcoming.over} begins.
      </p>

      <div className="upcoming-over">
        <span>INNINGS {upcoming.innings}</span>
        <strong>Over {upcoming.over}</strong>
      </div>

      <p className="bucket-label">Runs scored in Over {upcoming.over}:</p>

      <div className="bucket-options">
        {BUCKETS.map((option) => (
          <button
            key={option}
            type="button"
            className={`bucket-option ${
              bucket === option || submittedBucket === option ? "selected" : ""
            }`}
            onClick={() => {
              setFormState({
                overKey: currentOverKey,
                bucket: option,
                submittedBucket: "",
                message: "",
                error: "",
              });
            }}
            disabled={loading || Boolean(submittedBucket)}
          >
            {option}
          </button>
        ))}
      </div>

      <button
        type="button"
        className="submit-prediction"
        onClick={handleSubmit}
        disabled={!bucket || loading || Boolean(submittedBucket)}
      >
        {loading
          ? "Submitting..."
          : submittedBucket
          ? `Predicted: ${submittedBucket} runs`
          : "Lock Prediction"}
      </button>

      {message && (
        <p className="alert alert-success" role="status">
          {message}
        </p>
      )}
      {error && (
        <p className="alert alert-error" role="alert">
          {error}
        </p>
      )}

      <p className="prediction-note">
        Exact bucket: 10 pts · Adjacent bucket: 3 pts · Locks when over starts
      </p>
    </section>
  );
}