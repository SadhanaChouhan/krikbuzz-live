import authService from "./authService";

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

const askService = {
  async askMatch(matchKey, question) {
    const response = await fetch(`${API_BASE_URL}/matches/${matchKey}/ask`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...authService.getAuthHeaders(),
      },
      body: JSON.stringify({ question }),
    });

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
      throw new Error(
        data.message || `Unable to answer question (${response.status})`
      );
    }

    return data.answer;
  },

  async simulateBall(matchKey) {
    const response = await fetch(
      `${API_BASE_URL}/matches/${matchKey}/simulate`,
      {
        method: "POST",
        headers: {
          ...authService.getAuthHeaders(),
        },
      }
    );

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
      throw new Error(
        data.message || `Unable to simulate ball (${response.status})`
      );
    }

    return data;
  },
};

export default askService;
