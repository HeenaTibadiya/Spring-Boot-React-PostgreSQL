import { create } from "zustand";
import axios from "axios";

const USER_STORAGE_KEY = "finance_auth_user";

const useAuthStore = create((set, get) => ({
  accessToken: null,
  user: null,
  isAuthenticated: false,
  setAuth: (accessToken, user) => {
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
    set({ accessToken, user, isAuthenticated: true });
  },
  clearAuth: () => {
    localStorage.removeItem(USER_STORAGE_KEY);
    set({ accessToken: null, user: null, isAuthenticated: false });
  },
  initializeAuth: async () => {
    const storedUser = localStorage.getItem(USER_STORAGE_KEY);
    if (!storedUser) {
      return;
    }

    try {
      const parsedUser = JSON.parse(storedUser);
      set({ user: parsedUser, isAuthenticated: true });

      const refreshResponse = await axios.post(
        `${import.meta.env.VITE_API_BASE_URL}/api/auth/refresh`,
        {},
        { withCredentials: true }
      );
      const accessToken = refreshResponse.data.accessToken;

      const response = await axios.get(
        `${import.meta.env.VITE_API_BASE_URL}/api/auth/me`,
        {
          withCredentials: true,
          headers: {
            Authorization: `Bearer ${accessToken}`,
          },
        }
      );

      const user = {
        name: response.data.name,
        email: response.data.email,
      };

      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
      set({ accessToken, user, isAuthenticated: true });
    } catch (error) {
      get().clearAuth();
    }
  },
}));

export default useAuthStore;
