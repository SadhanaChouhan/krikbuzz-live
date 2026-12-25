import { useCallback, useEffect, useRef, useState } from "react";

import chatService from "../../services/chatService";
import websocketService from "../../services/websocketService";

import "./ChatPanel.css";

export default function ChatPanel({ matchKey = "demo" }) {
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState("");
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");

  const subscriptionRef = useRef(null);
  const bottomRef = useRef(null);

  const addMessage = useCallback((message) => {
    if (!message?.id) return;

    setMessages((previous) => {
      if (previous.some((item) => item.id === message.id)) {
        return previous;
      }

      return [...previous, message].sort(
        (a, b) =>
          new Date(a.createdAt) - new Date(b.createdAt)
      );
    });
  }, []);

  // Load previous chat messages.
  useEffect(() => {
    let cancelled = false;

    async function loadMessages() {
      try {
        setLoading(true);
        setError("");

        const data = await chatService.getMessages(matchKey);

        if (!cancelled) {
          setMessages(
            [...data].sort(
              (a, b) =>
                new Date(a.createdAt) - new Date(b.createdAt)
            )
          );
        }
      } catch (err) {
        if (!cancelled) {
          setError(err.message);
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadMessages();

    return () => {
      cancelled = true;
    };
  }, [matchKey]);

  // Reuse the existing WebSocket connection.
  useEffect(() => {
    const handleConnection = () => {
      subscriptionRef.current?.unsubscribe();

      subscriptionRef.current = websocketService.subscribe(
        `/topic/matches/${matchKey}/chat`,
        addMessage
      );
    };

    const unsubscribeConnection =
      websocketService.onConnection(handleConnection);

    return () => {
      unsubscribeConnection();
      subscriptionRef.current?.unsubscribe();
      subscriptionRef.current = null;
    };
  }, [matchKey, addMessage]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({
      behavior: "smooth",
      block: "end",
    });
  }, [messages]);

  const handleSubmit = async (event) => {
    event.preventDefault();

    const messageText = text.trim();

    if (!messageText || sending) return;

    try {
      setSending(true);
      setError("");

      const savedMessage = await chatService.sendMessage(
        matchKey,
        messageText
      );

      addMessage(savedMessage);
      setText("");
    } catch (err) {
      setError(err.message);
    } finally {
      setSending(false);
    }
  };

  return (
    <section className="chat-panel">
      <div className="chat-heading">
        <div>
          <h3>Fan Chat</h3>
          <p>Discuss every moment of the match</p>
        </div>
        <span className="chat-live">LIVE</span>
      </div>

      <div
        className="chat-messages"
        aria-live="polite"
        aria-label="Match chat messages"
      >
        {loading ? (
          <p className="chat-empty">Loading messages...</p>
        ) : messages.length === 0 ? (
          <p className="chat-empty">
            No messages yet. Start the conversation!
          </p>
        ) : (
          messages.map((message) => (
            <article className="chat-message" key={message.id}>
              <div className="chat-message-meta">
                <strong>{message.userName}</strong>
                <time>
                  {message.createdAt
                    ? new Date(message.createdAt).toLocaleTimeString(
                        [],
                        { hour: "2-digit", minute: "2-digit" }
                      )
                    : ""}
                </time>
              </div>

              <p>{message.text}</p>
            </article>
          ))
        )}

        <div ref={bottomRef} />
      </div>

      {error && (
        <p className="chat-error" role="alert">
          {error}
        </p>
      )}

      <form className="chat-form" onSubmit={handleSubmit}>
        <label className="sr-only" htmlFor="chat-message">
          Write a chat message
        </label>

        <input
          id="chat-message"
          type="text"
          value={text}
          onChange={(event) => setText(event.target.value)}
          placeholder="Share your thoughts..."
          maxLength={500}
          disabled={sending}
          autoComplete="off"
        />

        <button
          type="submit"
          disabled={sending || !text.trim()}
        >
          {sending ? "Sending..." : "Send"}
        </button>
      </form>

      <p className="chat-hint">
        Messages are checked by AI moderation.
      </p>
    </section>
  );
}