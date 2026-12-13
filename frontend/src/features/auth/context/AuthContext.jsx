import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";

import api from "../../../api/client";
import authService from "../services/authService";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [accessToken, setAccessToken] = useState(() =>
    sessionStorage.getItem("accessToken"),
  );

  const [user, setUser] = useState(null);

  const [isInitializing, setIsInitializing] = useState(() =>
    Boolean(sessionStorage.getItem("accessToken")),
  );

  // Clears the local authentication session.
  const clearSession = useCallback(() => {
    sessionStorage.removeItem("accessToken");
    delete api.defaults.headers.common.Authorization;

    setAccessToken(null);
    setUser(null);
  }, []);

  // Restore and validate an existing session.
  useEffect(() => {
    const storedToken = sessionStorage.getItem("accessToken");

    if (!storedToken) {
      setIsInitializing(false);
      return;
    }

    api.defaults.headers.common.Authorization = `Bearer ${storedToken}`;

    authService
      .getCurrentUser()
      .then((response) => {
        const authenticatedUser = response?.data ?? response;

        setUser(authenticatedUser);
      })
      .catch(() => {
        clearSession();
      })
      .finally(() => {
        setIsInitializing(false);
      });
  }, [clearSession]);

  // Login and load the complete authenticated user profile.
  const login = useCallback(
    async (credentials) => {
      const response = await authService.login(credentials);
      const result = response?.data ?? response;

      if (!result?.accessToken) {
        throw new Error("Login response does not contain an access token.");
      }

      // Store the access token before requesting /auth/me.
      sessionStorage.setItem("accessToken", result.accessToken);

      api.defaults.headers.common.Authorization = `Bearer ${result.accessToken}`;

      setAccessToken(result.accessToken);

      try {
        // Fetch the authoritative user profile, including organization
        // memberships and effective business access.
        const currentUserResponse = await authService.getCurrentUser();

        const authenticatedUser =
          currentUserResponse?.data ?? currentUserResponse;

        if (!authenticatedUser?.userId) {
          throw new Error("Unable to load the authenticated user profile.");
        }

        setUser(authenticatedUser);

        return authenticatedUser;
      } catch (error) {
        // Do not leave a partially authenticated session behind.
        clearSession();
        throw error;
      }
    },
    [clearSession],
  );

  // Logout from the current frontend session.
  const logout = useCallback(() => {
    clearSession();
  }, [clearSession]);

  const value = useMemo(
    () => ({
      user,
      accessToken,
      isAuthenticated: Boolean(accessToken && user),
      isInitializing,
      login,
      logout,
    }),
    [user, accessToken, isInitializing, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth must be used inside AuthProvider");
  }

  return context;
}
