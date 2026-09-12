"use client";

import { create } from "zustand";

import { authApi } from "@/features/auth/api";
import type { AuthSession } from "@/features/auth/types";
import {
  clearSession,
  getSession,
  isAdmin,
  setSession,
} from "@/core/lib/auth-storage";
import type { LoginPayload, RoleName } from "@/core/types/api";

interface AuthState {
  session: AuthSession | null;
  isHydrating: boolean;
  /** État du formulaire de connexion, porté par le store pour éviter tout useState. */
  isLoggingIn: boolean;
  loginError: string | null;
  login: (payload: LoginPayload) => Promise<AuthSession>;
  logout: () => void;
  /** Relit la session depuis localStorage (appelé une fois au montage). */
  hydrate: () => void;
  clearLoginError: () => void;
}

function toSession(response: {
  user: {
    userId: number;
    username: string;
    name: string;
    role?: Array<{ roleName: string }>;
  };
  jwtToken: string;
}): AuthSession {
  return {
    token: response.jwtToken,
    userId: response.user.userId,
    username: response.user.username,
    name: response.user.name,
    roles: (response.user.role ?? []).map(
      (role) => role.roleName as RoleName,
    ),
  };
}

export const useAuthStore = create<AuthState>((set) => ({
  session: null,
  isHydrating: true,
  isLoggingIn: false,
  loginError: null,

  hydrate: () => {
    set({ session: getSession(), isHydrating: false });
  },

  login: async (payload) => {
    set({ isLoggingIn: true, loginError: null });
    try {
      const response = await authApi.login(payload);
      const session = toSession(response);
      setSession(session);
      set({ session, isLoggingIn: false, isHydrating: false });
      return session;
    } catch (err) {
      const message =
        err instanceof Error ? err.message : "Une erreur inattendue est survenue.";
      set({ isLoggingIn: false, loginError: message });
      throw err;
    }
  },

  logout: () => {
    clearSession();
    set({ session: null, isLoggingIn: false });
  },

  clearLoginError: () => set({ loginError: null }),
}));

export { isAdmin };
