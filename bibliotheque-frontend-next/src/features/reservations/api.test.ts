import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { reservationsApi } from "./api";

// Mock du client HTTP
vi.mock("@/core/http", () => ({
  http: {
    get: vi.fn(),
    post: vi.fn(),
    patch: vi.fn(),
    delete: vi.fn(),
  },
}));

import { http } from "@/core/http";

const mockedHttp = vi.mocked(http);

describe("reservationsApi", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  describe("list", () => {
    it("should call GET /api/reservations without params when no filters", async () => {
      mockedHttp.get.mockResolvedValue([]);

      const result = await reservationsApi.list();

      expect(mockedHttp.get).toHaveBeenCalledWith("/api/reservations", {
        params: undefined,
      });
      expect(result).toEqual([]);
    });

    it("should pass statut filter when provided", async () => {
      mockedHttp.get.mockResolvedValue([]);

      await reservationsApi.list({ statut: "EN_ATTENTE" });

      expect(mockedHttp.get).toHaveBeenCalledWith("/api/reservations", {
        params: { statut: "EN_ATTENTE" },
      });
    });

    it("should pass adherentId filter when provided", async () => {
      mockedHttp.get.mockResolvedValue([]);

      await reservationsApi.list({ adherentId: 10 });

      expect(mockedHttp.get).toHaveBeenCalledWith("/api/reservations", {
        params: { adherentId: 10 },
      });
    });

    it("should pass both filters when both provided", async () => {
      mockedHttp.get.mockResolvedValue([]);

      await reservationsApi.list({ statut: "EN_ATTENTE", adherentId: 10 });

      expect(mockedHttp.get).toHaveBeenCalledWith("/api/reservations", {
        params: { statut: "EN_ATTENTE", adherentId: 10 },
      });
    });

    it("should not send empty filters", async () => {
      mockedHttp.get.mockResolvedValue([]);

      await reservationsApi.list({});

      expect(mockedHttp.get).toHaveBeenCalledWith("/api/reservations", {
        params: undefined,
      });
    });
  });

  describe("getById", () => {
    it("should call GET /api/reservations/{id}", async () => {
      mockedHttp.get.mockResolvedValue({ id: 1 });

      const result = await reservationsApi.getById(1);

      expect(mockedHttp.get).toHaveBeenCalledWith("/api/reservations/1");
      expect(result).toEqual({ id: 1 });
    });
  });

  describe("create", () => {
    it("should call POST /api/reservations with payload", async () => {
      mockedHttp.post.mockResolvedValue({ id: 1, livreId: 5 });

      const payload = { livreId: 5, adherentId: 10 };
      const result = await reservationsApi.create(payload);

      expect(mockedHttp.post).toHaveBeenCalledWith(
        "/api/reservations",
        payload
      );
      expect(result).toEqual({ id: 1, livreId: 5 });
    });
  });

  describe("annuler", () => {
    it("should call PATCH /api/reservations/{id}/annuler", async () => {
      mockedHttp.patch.mockResolvedValue({ id: 1, statut: "ANNULEE" });

      const result = await reservationsApi.annuler(1);

      expect(mockedHttp.patch).toHaveBeenCalledWith(
        "/api/reservations/1/annuler",
        {}
      );
      expect(result).toEqual({ id: 1, statut: "ANNULEE" });
    });
  });

  describe("remove", () => {
    it("should call DELETE /api/reservations/{id}", async () => {
      mockedHttp.delete.mockResolvedValue(undefined);

      await reservationsApi.remove(3);

      expect(mockedHttp.delete).toHaveBeenCalledWith("/api/reservations/3");
    });
  });
});
