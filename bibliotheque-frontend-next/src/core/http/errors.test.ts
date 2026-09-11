import { describe, it, expect } from "vitest";
import { ApiError, toApiError, isApiError } from "./errors";

describe("ApiError", () => {
  it("should create error with code and default message", () => {
    const error = new ApiError("UNAUTHORIZED");

    expect(error.code).toBe("UNAUTHORIZED");
    expect(error.name).toBe("ApiError");
    expect(error.message).toContain("session");
    expect(error.status).toBeUndefined();
    expect(error.isNetworkError).toBe(false);
  });

  it("should create error with status and server message", () => {
    const error = new ApiError("FORBIDDEN", {
      status: 403,
      serverMessage: "Accès refusé",
    });

    expect(error.code).toBe("FORBIDDEN");
    expect(error.status).toBe(403);
    expect(error.message).toBe("Accès refusé");
  });

  it("should detect network errors", () => {
    expect(new ApiError("NETWORK").isNetworkError).toBe(true);
    expect(new ApiError("TIMEOUT").isNetworkError).toBe(true);
    expect(new ApiError("UNAUTHORIZED").isNetworkError).toBe(false);
  });
});

describe("isApiError", () => {
  it("should return true for ApiError instances", () => {
    expect(isApiError(new ApiError("UNKNOWN"))).toBe(true);
  });

  it("should return false for non-ApiError values", () => {
    expect(isApiError(new Error("test"))).toBe(false);
    expect(isApiError(null)).toBe(false);
    expect(isApiError("string")).toBe(false);
  });
});

describe("toApiError", () => {
  it("should return ApiError unchanged if already ApiError", () => {
    const original = new ApiError("CONFLICT");
    const result = toApiError(original);

    expect(result).toBe(original);
  });

  it("should convert non-axios errors to UNKNOWN", () => {
    const result = toApiError(new Error("random"));

    expect(result.code).toBe("UNKNOWN");
  });

  it("should convert null to UNKNOWN", () => {
    const result = toApiError(null);

    expect(result.code).toBe("UNKNOWN");
  });

  it("should map 401 to UNAUTHORIZED", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 401, data: { message: "Unauthorized" } },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("UNAUTHORIZED");
    expect(result.status).toBe(401);
  });

  it("should map 403 to FORBIDDEN", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 403, data: { message: "Forbidden" } },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("FORBIDDEN");
    expect(result.status).toBe(403);
  });

  it("should map 404 to NOT_FOUND", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 404, data: null },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("NOT_FOUND");
    expect(result.status).toBe(404);
  });

  it("should map 409 to CONFLICT", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 409, data: { message: "RG-03 violée" } },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("CONFLICT");
    expect(result.status).toBe(409);
  });

  it("should map 500 to SERVER", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 500, data: null },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("SERVER");
    expect(result.status).toBe(500);
  });

  it("should map no response to NETWORK", () => {
    const axiosError = {
      isAxiosError: true,
      response: undefined,
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("NETWORK");
  });

  it("should map ECONNABORTED to TIMEOUT", () => {
    const axiosError = {
      isAxiosError: true,
      response: undefined,
      config: {},
      code: "ECONNABORTED",
    };

    const result = toApiError(axiosError);

    expect(result.code).toBe("TIMEOUT");
  });

  it("should extract server message from response data", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 409, data: { message: "RG-03: limite atteinte" } },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.serverMessage).toBe("RG-03: limite atteinte");
  });

  it("should extract error field from response data", () => {
    const axiosError = {
      isAxiosError: true,
      response: { status: 400, data: { error: "Données invalides" } },
      config: {},
      code: undefined,
    };

    const result = toApiError(axiosError);

    expect(result.serverMessage).toBe("Données invalides");
  });
});
