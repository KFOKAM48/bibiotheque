"use client";

import { useAuthStore } from "@/features/auth/store";

/** Hook unique pour lire/agir sur la session depuis n'importe quel composant. */
export function useAuth() {
  const session = useAuthStore((state) => state.session);
  const isHydrating = useAuthStore((state) => state.isHydrating);
  const isLoggingIn = useAuthStore((state) => state.isLoggingIn);
  const loginError = useAuthStore((state) => state.loginError);
  const login = useAuthStore((state) => state.login);
  const logout = useAuthStore((state) => state.logout);
  const hydrate = useAuthStore((state) => state.hydrate);
  const clearLoginError = useAuthStore((state) => state.clearLoginError);

  return {
    session,
    isHydrating,
    isLoggingIn,
    loginError,
    login,
    logout,
    hydrate,
    clearLoginError,
    isAuthenticated: session !== null,
    isAdmin: session?.roles.includes("Admin") ?? false,
  };
}
