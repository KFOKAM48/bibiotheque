/**
 * Persistance de la session côté navigateur (localStorage).
 * Toutes les fonctions sont sans danger pour le SSR (Next.js) :
 * si `window` n'existe pas, elles retournent des valeurs neutres.
 */
import type { RoleName } from "@/core/types/api";

export interface AuthSession {
  token: string;
  userId: number;
  username: string;
  name: string;
  roles: RoleName[];
}

const SESSION_KEY = "bibliotheque.session";

const isBrowser = typeof window !== "undefined";

function safeParse(raw: string | null): AuthSession | null {
  if (!raw) return null;
  try {
    return JSON.parse(raw) as AuthSession;
  } catch {
    return null;
  }
}

export function getSession(): AuthSession | null {
  if (!isBrowser) return null;
  return safeParse(window.localStorage.getItem(SESSION_KEY));
}

export function setSession(session: AuthSession): void {
  if (!isBrowser) return;
  window.localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

export function clearSession(): void {
  if (!isBrowser) return;
  window.localStorage.removeItem(SESSION_KEY);
}

/** Le rôle "Admin" étant prioritaire, on le teste en premier. */
export function isAdmin(session: AuthSession | null): boolean {
  return session?.roles.includes("Admin") ?? false;
}

export function hasRole(session: AuthSession | null, role: RoleName): boolean {
  return session?.roles.includes(role) ?? false;
}
