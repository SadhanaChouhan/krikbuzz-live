import authService from "./authService";

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

async function handleResponse(response) {
  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(
      data.message || data.detail || `Request failed: ${response.status}`
    );
  }

  return data;
}

const predictionService = {
  async submitPrediction(matchKey, prediction) {
    const response = await fetch(
      `${API_BASE_URL}/matches/${matchKey}/predictions`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          ...authService.getAuthHeaders(),
        },
        body: JSON.stringify(prediction),
      }
    );

    return handleResponse(response);
  },

  async getLeaderboard(matchKey) {
    const response = await fetch(
      `${API_BASE_URL}/matches/${matchKey}/leaderboard`,
      {
        headers: {
          ...authService.getAuthHeaders(),
        },
      }
    );

    return handleResponse(response);
  },
};

export default predictionService;