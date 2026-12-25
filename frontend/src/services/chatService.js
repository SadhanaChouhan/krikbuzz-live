import authService from "./authService";

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

const chatService = {
  async getMessages(matchKey) {
    const response = await fetch(
      `${API_BASE_URL}/matches/${matchKey}/chat`,
      {
        method: "GET",
        headers: {
          ...authService.getAuthHeaders(),
        },
      }
    );

    const data = await response.json().catch(() => []);

    if (!response.ok) {
      throw new Error(
        data.message || `Unable to load chat (${response.status})`
      );
    }

    return Array.isArray(data) ? data : data.messages ?? [];
  },

  async sendMessage(matchKey, text) {
    const response = await fetch(
      `${API_BASE_URL}/matches/${matchKey}/chat`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...authService.getAuthHeaders(),
        },
        body: JSON.stringify({ text }),
      }
    );

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
      throw new Error(
        data.message || `Unable to send message (${response.status})`
      );
    }

    return data;
  },
};

export default chatService;