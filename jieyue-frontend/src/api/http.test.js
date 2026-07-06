import { beforeEach, describe, expect, it, vi } from "vitest";
import {
  apiRequest,
  apiUploadRequest,
  clearStoredToken,
  ensureAuthToken,
  readStoredToken,
  storeToken,
} from "./http";

describe("http api helpers", () => {
  beforeEach(() => {
    clearStoredToken();
    vi.restoreAllMocks();
    global.fetch = vi.fn();
  });

  it("adds the stored token to normal api requests through the global interceptor", async () => {
    storeToken("token-123");
    global.fetch.mockResolvedValue(new Response("{}", { status: 200 }));

    await apiRequest("/api/orders/import/template");

    const [, options] = global.fetch.mock.calls[0];
    expect(options.headers).toBeInstanceOf(Headers);
    expect(options.headers.get("Authorization")).toBe("Bearer token-123");
    expect(options.headers.get("X-Auth-Token")).toBe("token-123");
  });

  it("adds the stored token to FormData upload requests without changing the body", async () => {
    storeToken("token-123");
    const formData = new FormData();
    formData.append("file", new File(["x"], "orders.xlsx"));
    global.fetch.mockResolvedValue(new Response("{}", { status: 200 }));

    await apiUploadRequest("/api/orders/import", {
      method: "POST",
      body: formData,
    });

    const [url, options] = global.fetch.mock.calls[0];
    expect(url).toBe("/api/orders/import");
    expect(options.body).toBe(formData);
    expect(options.headers.get("Authorization")).toBe("Bearer token-123");
    expect(options.headers.get("X-Auth-Token")).toBe("token-123");
    expect(options.headers.has("Content-Type")).toBe(false);
  });

  it("does not attach an old token to the login request", async () => {
    storeToken("token-123");
    global.fetch.mockResolvedValue(new Response("{}", { status: 200 }));

    await apiRequest("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: "{}",
    });

    const [, options] = global.fetch.mock.calls[0];
    expect(options.headers.get("Authorization")).toBeNull();
    expect(options.headers.get("X-Auth-Token")).toBeNull();
  });

  it("clears the stored token when an authenticated api request returns 401", async () => {
    storeToken("token-123");
    global.fetch.mockResolvedValue(new Response("{}", { status: 401 }));

    await apiUploadRequest("/api/orders/import", {
      method: "POST",
      body: new FormData(),
    });

    expect(readStoredToken()).toBeNull();
  });

  it("throws before upload when token is missing", () => {
    expect(() => ensureAuthToken("导入订单")).toThrow("未登录或登录已失效，请重新登录后再导入订单");
  });
});
