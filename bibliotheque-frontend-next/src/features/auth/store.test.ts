import { describe, it, expect, beforeEach, vi } from "vitest";
import { useAuthStore } from "./store";

// Mock authApi
vi.mock("@/features/auth/api", () => ({
  authApi: {
    login: vi.fn(),
  },
}));

// Mock auth-storage
vi.mock("@/core/lib/auth-storage", () => ({
  getSession: vi.fn(() => null),
  setSession: vi.fn(),
  clearSession: vi.fn(),
  isAdmin: vi.fn(() => false),
}));

import { authApi } from "@/features/auth/api";
import { setSession, clearSession, getSession } from "@/core/lib/auth-storage";

const mockedAuthApi = vi.mocked(authApi);
const mockedSetSession = vi.mocked(setSession);
const mockedClearSession = vi.mocked(clearSession);
const mockedGetSession = vi.mocked(getSession);

describe("useAuthStore", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    // Reset store state
    useAuthStore.setState({
      session: null,
      isHydrating: false,
      isLoggingIn: false,
      loginError: null,
    });
  });

  describe("login", () => {
    it("should set session on successful login", async () => {
      const mockResponse = {
        user: {
          userId: 10,
          username: "jean",
          name: "Jean Dupont",
          role: [{ roleName: "User" }],
        },
        jwtToken: "test-token",
      };

      mockedAuthApi.login.mockResolvedValue(mockResponse as any);

      const session = await useAuthStore.getState().login({
        username: "jean",
        password: "pass",
      });

      expect(session.token).toBe("test-token");
      expect(session.userId).toBe(10);
      expect(session.username).toBe("jean");
      expect(session.name).toBe("Jean Dupont");
      expect(session.roles).toEqual(["User"]);
      expect(mockedSetSession).toHaveBeenCalledWith(session);
    });

    it("should set loginError on failed login", async () => {
      mockedAuthApi.login.mockRejectedValue(new Error("Identifiants incorrects"));

      await expect(
        useAuthStore.getState().login({
          username: "jean",
          password: "wrong",
        })
      ).rejects.toThrow();

      expect(useAuthStore.getState().loginError).toBe("Identifiants incorrects");
      expect(useAuthStore.getState().isLoggingIn).toBe(false);
    });

    it("should clear loginError before login attempt", async () => {
      useAuthStore.setState({ loginError: "Previous error" });

      mockedAuthApi.login.mockRejectedValue(new Error("fail"));

      await expect(
        useAuthStore.getState().login({
          username: "jean",
          password: "pass",
        })
      ).rejects.toThrow();

      expect(useAuthStore.getState().loginError).toBe("fail");
    });
  });

  describe("logout", () => {
    it("should clear session and localStorage", () => {
      useAuthStore.setState({
        session: {
          token: "token",
          userId: 10,
          username: "jean",
          name: "Jean",
          roles: ["User"],
        },
      });

      useAuthStore.getState().logout();

      expect(useAuthStore.getState().session).toBeNull();
      expect(mockedClearSession).toHaveBeenCalled();
    });
  });

  describe("clearLoginError", () => {
    it("should clear loginError", () => {
      useAuthStore.setState({ loginError: "Some error" });

      useAuthStore.getState().clearLoginError();

      expect(useAuthStore.getState().loginError).toBeNull();
    });
  });
});
