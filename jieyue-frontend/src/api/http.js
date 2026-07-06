const TOKEN_KEY = "jieyue_auth_token";
const DEFAULT_TIMEOUT_MS = 8000;
const UPLOAD_TIMEOUT_MS = 120000;

function debugLog(...args) {
  if (typeof console !== "undefined") {
    console.warn("[jieyue-api]", ...args);
  }
}

export function readStoredToken() {
  if (typeof sessionStorage === "undefined") {
    return null;
  }
  return sessionStorage.getItem(TOKEN_KEY) || localStorage.getItem(TOKEN_KEY);
}

export function storeToken(token) {
  if (!token || typeof token !== "string" || typeof sessionStorage === "undefined") {
    return;
  }
  sessionStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(TOKEN_KEY, token);
}

export function clearStoredToken() {
  if (typeof sessionStorage !== "undefined") {
    sessionStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(TOKEN_KEY);
  }
}

export function authHeaders(extra = {}) {
  const headers = new Headers(extra);
  const token = readStoredToken();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
    headers.set("X-Auth-Token", token);
  }
  return headers;
}

export function ensureAuthToken(action = "继续操作") {
  const token = readStoredToken();
  if (!token) {
    throw new Error(`未登录或登录已失效，请重新登录后再${action}`);
  }
  return token;
}

function shouldAttachToken(url) {
  return typeof url === "string"
    && url.startsWith("/api/")
    && url !== "/api/auth/login";
}

function shouldClearTokenOn401(url) {
  return url !== "/api/auth/login";
}

function tokenPreview() {
  const token = readStoredToken();
  if (!token) {
    return "missing";
  }
  return `${token.slice(0, 8)}...`;
}

function withGlobalAuthHeaders(url, headers) {
  const merged = new Headers(headers || {});
  const token = readStoredToken();
  if (token && shouldAttachToken(url)) {
    merged.set("Authorization", `Bearer ${token}`);
    merged.set("X-Auth-Token", token);
  }
  return merged;
}

export async function apiRequest(url, options = {}, config = {}) {
  const timeoutMs = config.timeoutMs ?? DEFAULT_TIMEOUT_MS;
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), timeoutMs);
  const { headers, ...rest } = options;
  const requestHeaders = withGlobalAuthHeaders(url, headers);
  const debug = config.debug ?? url.includes("/import");

  if (debug) {
    debugLog("request", {
      url,
      method: rest.method ?? "GET",
      timeoutMs,
      token: tokenPreview(),
      hasAuthHeader: requestHeaders.has("Authorization"),
    });
  }

  try {
    const response = await fetch(url, {
      ...rest,
      headers: requestHeaders,
      signal: controller.signal,
    });
    if (debug) {
      debugLog("response", { url, status: response.status, ok: response.ok });
    }
    if (response.status === 401 && shouldClearTokenOn401(url)) {
      debugLog("clear token due to 401", { url });
      clearStoredToken();
    }
    return response;
  } catch (error) {
    if (debug) {
      debugLog("request failed", { url, error: error?.name || error?.message || error });
    }
    if (error.name === "AbortError") {
      const message = timeoutMs > DEFAULT_TIMEOUT_MS
        ? "导入超时，请缩小文件后重试，或确认后端服务正常"
        : "请求超时，请确认后端服务已启动";
      throw new Error(message);
    }
    throw new Error("无法连接服务器，请确认后端已启动（端口 8080）");
  } finally {
    clearTimeout(timeoutId);
  }
}

export function apiUploadRequest(url, options = {}) {
  return apiRequest(url, options, { timeoutMs: UPLOAD_TIMEOUT_MS, debug: true });
}

export async function parseApiError(response, fallback) {
  const payload = await response.json().catch(() => ({}));
  debugLog("api error body", { status: response.status, payload });
  throw new Error(payload.message || fallback);
}
