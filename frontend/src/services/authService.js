const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

const TOKEN_KEY = "krikbuzz_token";
const USER_KEY = "krikbuzz_user";

const authService = {
  async signup(name, email, password) {
    const response = await fetch(`${API_BASE_URL}/auth/signup`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ name, email, password }),
    });

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
      throw new Error(data.message || `Registration failed (${response.status})`);
    }

    if (data.token && data.user) {
      sessionStorage.setItem(TOKEN_KEY, data.token);
      sessionStorage.setItem(USER_KEY, JSON.stringify(data.user));
    }

    return data;
  },

  async login(email, password) {
    const response = await fetch(`${API_BASE_URL}/auth/login`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ email, password }),
    });

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
      throw new Error(data.message || `Login failed (${response.status})`);
    }

    if (!data.token) {
      throw new Error("Login response does not contain JWT token");
    }

    sessionStorage.setItem(TOKEN_KEY, data.token);
    sessionStorage.setItem(USER_KEY, JSON.stringify(data.user));

    return data;
  },

  getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
  },

  getUser() {
    const user = sessionStorage.getItem(USER_KEY);
    if (!user) return null;

    try {
      return JSON.parse(user);
    } catch {
      sessionStorage.removeItem(USER_KEY);
      return null;
    }
  },

  logout() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
  },

  getAuthHeaders() {
    const token = this.getToken();

    return token
      ? { Authorization: `Bearer ${token}` }
      : {};
  },
};

export default authService;