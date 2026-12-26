const RAW_WS_URL =
  import.meta.env.VITE_WS_BASE_URL || "http://localhost:8080/ws";

function buildWsUrl(matchKey, since) {
  const wsBase = RAW_WS_URL.replace(/^http:/i, "ws:").replace(/^https:/i, "wss:");
  const separator = wsBase.includes("?") ? "&" : "?";
  return `${wsBase}${separator}matchId=${encodeURIComponent(matchKey)}&since=${encodeURIComponent(since)}`;
}

class WebSocketService {
  socket = null;
  reconnectTimer = null;
  shouldReconnect = false;
  config = null;
  messageListeners = new Map();

  connect({ matchKey = "demo", getSince = () => 0, onConnected, onDisconnected, onError }) {
    this.disconnect();
    this.shouldReconnect = true;
    this.config = { matchKey, getSince, onConnected, onDisconnected, onError };
    this.openSocket();
  }

  openSocket() {
    if (!this.config || !this.shouldReconnect) return;

    const { matchKey, getSince, onConnected, onDisconnected, onError } = this.config;
    const since = Math.max(0, Number(getSince?.() ?? 0) || 0);
    const url = buildWsUrl(matchKey, since);

    const ws = new WebSocket(url);
    this.socket = ws;

    ws.onopen = () => {
      if (this.socket !== ws) return;
      onConnected?.();
    };

    ws.onmessage = (event) => {
      if (this.socket !== ws) return;
      try {
        const payload = JSON.parse(event.data);
        const type = payload?.type;
        if (!type) return;

        const listeners = this.messageListeners.get(type);
        if (listeners) {
          listeners.forEach((callback) => callback(payload));
        }
      } catch (error) {
        console.error("Invalid WebSocket message:", error);
      }
    };

    ws.onerror = (error) => {
      if (this.socket !== ws) return;
      onError?.(error);
    };

    ws.onclose = () => {
      if (this.socket !== ws) return;
      this.socket = null;
      onDisconnected?.();

      if (this.shouldReconnect) {
        this.reconnectTimer = setTimeout(() => {
          this.openSocket();
        }, 2500);
      }
    };
  }

  onMessage(type, callback) {
    if (!this.messageListeners.has(type)) {
      this.messageListeners.set(type, new Set());
    }
    const set = this.messageListeners.get(type);
    set.add(callback);

    return () => {
      set.delete(callback);
    };
  }

  disconnect() {
    this.shouldReconnect = false;
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.socket) {
      const ws = this.socket;
      this.socket = null;
      ws.close();
    }
  }
}

const websocketService = new WebSocketService();

export default websocketService;
