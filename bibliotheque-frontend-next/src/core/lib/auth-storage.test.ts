import { describe, it, expect, beforeEach, vi } from "vitest";
import {
  getSession,
  setSession,
  clearSession,
  isAdmin,
  hasRole,
  type AuthSession,
} from "./auth-storage";

// Mock localStorage
const localStorageMock = (() => {
  let store: Record<string, string> = {};
  return {
    getItem: (key: string) => store[key] ?? null,
    setItem: (key: string, value: string) => {
      store[key] = value;
    },
    removeItem: (key: string) => {
      delete store[key];
    },
    clear: () => {
      store = {};
    },
  };
})();

// Stub window.localStorage
vi.stubGlobal("localStorage", localStorageMock);

const SESSION_KEY = "bibliotheque.session";

const mockSession: AuthSession = {
  token: "test-jwt-token",
  userId: 10,
  username: "jean",
  name: "Jean Dupont",
  roles: ["User"],
};

const adminSession: AuthSession = {
  token: "admin-jwt-token",
  userId: 1,
  username: "admin",
  name: "Admin",
  roles: ["Admin"],
};

describe("auth-storage", () => {
  beforeEach(() => {
    localStorageMock.clear();
  });

  describe("getSession", () => {
    it("should return null when no session stored", () => {
      expect(getSession()).toBeNull();
    });

    it("should return session when valid JSON stored", () => {
      localStorageMock.setItem(SESSION_KEY, JSON.stringify(mockSession));

      const session = getSession();

      expect(session).toEqual(mockSession);
    });

    it("should return null when invalid JSON stored", () => {
      localStorageMock.setItem(SESSION_KEY, "not-json");

      expect(getSession()).toBeNull();
    });
  });

  describe("setSession", () => {
    it("should store session in localStorage", () => {
      setSession(mockSession);

      const stored = localStorageMock.getItem(SESSION_KEY);
      expect(stored).toBe(JSON.stringify(mockSession));
    });
  });

  describe("clearSession", () => {
    it("should remove session from localStorage", () => {
      setSession(mockSession);
      clearSession();

      expect(getSession()).toBeNull();
    });
  });

  describe("isAdmin", () => {
    it("should return true for admin session", () => {
      expect(isAdmin(adminSession)).toBe(true);
    });

    it("should return false for regular user session", () => {
      expect(isAdmin(mockSession)).toBe(false);
    });

    it("should return false for null session", () => {
      expect(isAdmin(null)).toBe(false);
    });
  });

  describe("hasRole", () => {
    it("should return true when session has the role", () => {
      expect(hasRole(mockSession, "User")).toBe(true);
    });

    it("should return false when session does not have the role", () => {
      expect(hasRole(mockSession, "Admin")).toBe(false);
    });

    it("should return false for null session", () => {
      expect(hasRole(null, "User")).toBe(false);
    });
  });
});
