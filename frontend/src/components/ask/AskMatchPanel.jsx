import { useEffect, useRef, useState } from "react";
import askService from "../../services/askService";

const QUICK_QUESTIONS = [
  "Who is the top scorer?",
  "What is the current score?",
  "How many sixes so far?",
  "What is the run rate?",
];

function getSpeechRecognitionCtor() {
  if (typeof window === "undefined") return null;
  return window.SpeechRecognition || window.webkitSpeechRecognition || null;
}

export default function AskMatchPanel({ matchKey = "demo" }) {
  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState("");
  const [lastQuestion, setLastQuestion] = useState("");
  const [loading, setLoading] = useState(false);
  const [listening, setListening] = useState(false);
  const [voiceReply, setVoiceReply] = useState(true);
  const [error, setError] = useState("");

  const recognitionRef = useRef(null);
  const speechSupported = Boolean(getSpeechRecognitionCtor());
  const ttsSupported =
    typeof window !== "undefined" && "speechSynthesis" in window;

  const speakText = (text) => {
    if (!ttsSupported || !text) return;
    try {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.lang = "en-US";
      utterance.rate = 1.0;
      window.speechSynthesis.speak(utterance);
    } catch {
      // Ignore speech synthesis errors
    }
  };

  useEffect(() => {
    return () => {
      recognitionRef.current?.abort();
      if (typeof window !== "undefined" && "speechSynthesis" in window) {
        window.speechSynthesis.cancel();
      }
    };
  }, []);

  const submitQuestion = async (rawQuestion, shouldSpeak = false) => {
    const trimmed = rawQuestion.trim();
    if (!trimmed || loading) return;

    setLoading(true);
    setError("");
    setLastQuestion(trimmed);

    try {
      const response = await askService.askMatch(matchKey, trimmed);
      const finalAnswer =
        response || "I don't have enough match data to answer that.";
      setAnswer(finalAnswer);
      setQuestion("");

      if (shouldSpeak && voiceReply) {
        speakText(finalAnswer);
      }
    } catch (err) {
      setError(err.message || "Unable to get an answer right now.");
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    submitQuestion(question, false);
  };

  const handleVoiceToggle = () => {
    const SpeechRecognition = getSpeechRecognitionCtor();
    if (!SpeechRecognition) {
      setError("Voice input is not supported in this browser.");
      return;
    }

    if (listening) {
      recognitionRef.current?.stop();
      setListening(false);
      return;
    }

    setError("");
    const recognition = new SpeechRecognition();
    recognition.lang = "en-US";
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;

    recognition.onstart = () => {
      setListening(true);
    };

    recognition.onresult = (event) => {
      const transcript = event.results?.[0]?.[0]?.transcript?.trim();
      setListening(false);
      if (transcript) {
        setQuestion(transcript);
        submitQuestion(transcript, true);
      }
    };

    recognition.onerror = (event) => {
      setListening(false);
      if (event.error !== "aborted") {
        setError(`Voice recognition error: ${event.error}`);
      }
    };

    recognition.onend = () => {
      setListening(false);
    };

    recognitionRef.current = recognition;
    recognition.start();
  };

  return (
    <section className="ask-panel" aria-labelledby="ask-match-heading">
      <div className="section-heading">
        <h3 id="ask-match-heading">Ask the Match</h3>
        <div className="ask-heading-actions">
          {ttsSupported && (
            <button
              type="button"
              className={`voice-toggle-btn ${voiceReply ? "active" : ""}`}
              onClick={() => setVoiceReply((prev) => !prev)}
              aria-pressed={voiceReply}
              title="Read voice answers aloud"
            >
              {voiceReply ? "🔊 Voice On" : "🔇 Voice Off"}
            </button>
          )}
          <span className="prediction-badge">AI Q&amp;A</span>
        </div>
      </div>

      <p className="prediction-subtitle">
        Type or speak a question — answered strictly from live stored match data.
      </p>

      <div className="quick-questions" role="group" aria-label="Sample questions">
        {QUICK_QUESTIONS.map((sample) => (
          <button
            key={sample}
            type="button"
            className="chip-btn"
            disabled={loading}
            onClick={() => submitQuestion(sample, false)}
          >
            {sample}
          </button>
        ))}
      </div>

      <form className="ask-form" onSubmit={handleSubmit}>
        <label className="sr-only" htmlFor="ask-match-input">
          Ask a question about the match
        </label>
        <input
          id="ask-match-input"
          type="text"
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder={
            listening ? "Listening... speak your question" : "e.g. Who is the top scorer?"
          }
          maxLength={500}
          disabled={loading}
        />
        {speechSupported && (
          <button
            type="button"
            className={`mic-btn ${listening ? "listening" : ""}`}
            onClick={handleVoiceToggle}
            disabled={loading}
            aria-label={listening ? "Stop voice input" : "Ask by voice"}
            title={listening ? "Stop listening" : "Ask by voice"}
          >
            {listening ? "⏹" : "🎤"}
          </button>
        )}
        <button type="submit" disabled={loading || !question.trim()}>
          {loading ? "Asking..." : "Ask"}
        </button>
      </form>

      {error && (
        <p className="alert alert-error" role="alert">
          {error}
        </p>
      )}

      <div className="ask-answer" aria-live="polite">
        {loading ? (
          <p className="empty">Checking stored match data...</p>
        ) : answer ? (
          <>
            <div className="ask-answer-header">
              <p className="ask-question-echo">Q: {lastQuestion}</p>
              {ttsSupported && (
                <button
                  type="button"
                  className="replay-voice-btn"
                  onClick={() => speakText(answer)}
                  aria-label="Read answer aloud"
                >
                  🔊 Listen
                </button>
              )}
            </div>
            <p className="ask-answer-text">{answer}</p>
          </>
        ) : (
          <p className="empty">
            Pick a quick question, type one, or tap 🎤 to ask by voice.
          </p>
        )}
      </div>
    </section>
  );
}
