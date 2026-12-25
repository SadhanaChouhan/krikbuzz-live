import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";

if (typeof globalThis.global === "undefined") {
  globalThis.global = globalThis;
}

const WS_URL =
  import.meta.env.VITE_WS_BASE_URL || "http://localhost:8080/ws";

class WebSocketService {
  client = null;
  connectionListeners = new Set();

  connect(onConnected, onError, onDisconnected) {
    if (this.client?.active) return;

    this.client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      reconnectDelay: 2500,

      onConnect: () => {
        onConnected?.();

        this.connectionListeners.forEach((callback) => {
          callback();
        });
      },

      onDisconnect: () => {
        onDisconnected?.();
      },

      onWebSocketClose: () => {
        onDisconnected?.();
      },

      onStompError: (frame) => {
        console.error("WebSocket error:", frame.headers.message);
        onError?.(frame);
      },

      onWebSocketError: (error) => {
        console.error("WebSocket connection error:", error);
        onError?.(error);
      },
    });

    this.client.activate();
  }

  onConnection(callback) {
    this.connectionListeners.add(callback);

    if (this.client?.connected) {
      callback();
    }

    return () => {
      this.connectionListeners.delete(callback);
    };
  }

  subscribe(destination, callback) {
    if (!this.client?.connected) {
      console.error("WebSocket is not connected yet.");
      return null;
    }

    return this.client.subscribe(destination, (message) => {
      try {
        callback(JSON.parse(message.body));
      } catch (error) {
        console.error("Invalid WebSocket message:", error);
      }
    });
  }

  disconnect() {
    this.connectionListeners.clear();
    this.client?.deactivate();
    this.client = null;
  }
}

const websocketService = new WebSocketService();

export default websocketService;