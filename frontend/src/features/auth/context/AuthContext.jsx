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

const ACTIVE_BUSINESS_STORAGE_KEY = "activeBusinessId";

/**
 * Extract businesses from the authenticated user's effective access.
 *
 * Supports:
 * 1. user.businesses
 * 2. user.organizations[].businesses
 * 3. user.businessAccesses
 * 4. user.effectiveBusinessAccesses
 */
function extractBusinesses(user) {
  if (!user) return [];

  const directBusinesses =
    user.businesses ?? user.effectiveBusinessAccesses ?? user.businessAccesses;

  if (Array.isArray(directBusinesses)) {
    return directBusinesses;
  }

  if (Array.isArray(user.organizations)) {
    return user.organizations.flatMap((organization) =>
      (organization.businesses ?? []).map((business) => ({
        ...business,
        organizationId: business.organizationId ?? organization.organizationId,
        organizationName:
          business.organizationName ?? organization.organizationName,
      })),
    );
  }

  return [];
}

function getBusinessId(business) {
  return business?.businessId ?? business?.id ?? null;
}

export function AuthProvider({ children }) {
  const [accessToken, setAccessToken] = useState(() =>
    sessionStorage.getItem("accessToken"),
  );

  const [user, setUser] = useState(null);

  const [activeBusinessId, setActiveBusinessId] = useState(() =>
    sessionStorage.getItem(ACTIVE_BUSINESS_STORAGE_KEY),
  );

  const [isInitializing, setIsInitializing] = useState(() =>
    Boolean(sessionStorage.getItem("accessToken")),
  );

  // Clears the local authentication and business session.
  const clearSession = useCallback(() => {
    sessionStorage.removeItem("accessToken");
    sessionStorage.removeItem(ACTIVE_BUSINESS_STORAGE_KEY);

    delete api.defaults.headers.common.Authorization;

    setAccessToken(null);
    setUser(null);
    setActiveBusinessId(null);
  }, []);

  // Restore and validate an existing session.
  useEffect(() => {
    const storedToken = sessionStorage.getItem("accessToken");

    if (!storedToken) {
      setIsInitializing(false);
      return;
    }

    let active = true;

    api.defaults.headers.common.Authorization = `Bearer ${storedToken}`;

    authService
      .getCurrentUser()
      .then((response) => {
        if (!active) return;

        const authenticatedUser = response?.data ?? response;
        setUser(authenticatedUser);
      })
      .catch(() => {
        if (active) {
          clearSession();
        }
      })
      .finally(() => {
        if (active) {
          setIsInitializing(false);
        }
      });

    return () => {
      active = false;
    };
  }, [clearSession]);

  // Login and load the complete authenticated user profile.
  const login = useCallback(
    async (credentials) => {
      const response = await authService.login(credentials);
      const result = response?.data ?? response;

      if (!result?.accessToken) {
        throw new Error("Login response does not contain an access token.");
      }

      sessionStorage.setItem("accessToken", result.accessToken);

      api.defaults.headers.common.Authorization = `Bearer ${result.accessToken}`;

      setAccessToken(result.accessToken);

      try {
        const currentUserResponse = await authService.getCurrentUser();

        const authenticatedUser =
          currentUserResponse?.data ?? currentUserResponse;

        if (!authenticatedUser?.userId) {
          throw new Error("Unable to load the authenticated user profile.");
        }

        setUser(authenticatedUser);

        return authenticatedUser;
      } catch (error) {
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

  // Resolve the authenticated user's available businesses.
  const businesses = useMemo(() => extractBusinesses(user), [user]);

  // Resolve the currently selected business.
  const activeBusiness = useMemo(() => {
    if (businesses.length === 0) return null;

    const selectedBusiness = businesses.find(
      (business) =>
        String(getBusinessId(business)) === String(activeBusinessId),
    );

    // If the saved business is no longer accessible, use the first
    // business returned by the authenticated user's effective access.
    return selectedBusiness ?? businesses[0];
  }, [businesses, activeBusinessId]);

  // Keep the selected business ID synchronized with the session.
  useEffect(() => {
    if (!activeBusiness) {
      sessionStorage.removeItem(ACTIVE_BUSINESS_STORAGE_KEY);
      return;
    }

    const businessId = getBusinessId(activeBusiness);

    if (businessId != null) {
      const normalizedId = String(businessId);

      if (normalizedId !== activeBusinessId) {
        setActiveBusinessId(normalizedId);
      }

      sessionStorage.setItem(ACTIVE_BUSINESS_STORAGE_KEY, normalizedId);
    }
  }, [activeBusiness, activeBusinessId]);

  // Change the active business.
  const selectActiveBusiness = useCallback(
    (businessOrId) => {
      const requestedId =
        typeof businessOrId === "object"
          ? getBusinessId(businessOrId)
          : businessOrId;

      if (requestedId == null) {
        throw new Error("A valid business ID is required.");
      }

      const accessibleBusiness = businesses.find(
        (business) => String(getBusinessId(business)) === String(requestedId),
      );

      if (!accessibleBusiness) {
        throw new Error("You do not have access to the selected business.");
      }

      const normalizedId = String(getBusinessId(accessibleBusiness));

      sessionStorage.setItem(ACTIVE_BUSINESS_STORAGE_KEY, normalizedId);

      setActiveBusinessId(normalizedId);

      return accessibleBusiness;
    },
    [businesses],
  );

  const value = useMemo(
    () => ({
      user,
      accessToken,

      isAuthenticated: Boolean(accessToken && user),
      isInitializing,

      // Available business context.
      businesses,
      activeBusiness,
      activeBusinessId: activeBusiness ? getBusinessId(activeBusiness) : null,

      // Authentication actions.
      login,
      logout,

      // Business selection action.
      selectActiveBusiness,
    }),
    [
      user,
      accessToken,
      isInitializing,
      businesses,
      activeBusiness,
      login,
      logout,
      selectActiveBusiness,
    ],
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
