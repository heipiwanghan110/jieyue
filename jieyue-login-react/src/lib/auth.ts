import type { AuthUser } from "../types/auth";

const TOKEN_KEY = "jieyue_auth_token";
const REQUEST_TIMEOUT_MS = 8000;

let memoryToken: string | null = null;

function isBrowser(): boolean {
  return typeof window !== "undefined" && typeof sessionStorage !== "undefined";
}

function readStoredToken(): string | null {
  if (memoryToken) {
    return memoryToken;
  }
  if (!isBrowser()) {
    return null;
  }
  return sessionStorage.getItem(TOKEN_KEY);
}

export function storeToken(token: string) {
  if (!token || typeof token !== "string") {
    return;
  }
  memoryToken = token;
  if (isBrowser()) {
    sessionStorage.setItem(TOKEN_KEY, token);
  }
}

export function clearStoredToken() {
  memoryToken = null;
  if (isBrowser()) {
    sessionStorage.removeItem(TOKEN_KEY);
  }
}

function authHeaders(): HeadersInit {
  const token = readStoredToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

async function request(url: string, options: RequestInit = {}) {
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    return await fetch(url, {
      ...options,
      signal: controller.signal,
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError") {
      throw new Error("请求超时，请确认后端服务已启动");
    }
    throw new Error("无法连接服务器，请确认后端已启动（端口 8080）");
  } finally {
    clearTimeout(timeoutId);
  }
}

export async function loginRequest(username: string, password: string): Promise<AuthUser> {
  const response = await request("/api/auth/login", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (!response.ok) {
    const payload = (await response.json().catch(() => ({}))) as { message?: string };
    throw new Error(payload.message || "用户名或密码错误，请检查后重试");
  }

  const user = (await response.json()) as AuthUser;
  if (user.token) {
    storeToken(user.token);
  }
  return user;
}

export async function fetchCurrentUser(): Promise<AuthUser | null> {
  const token = readStoredToken();
  if (!token) {
    return null;
  }

  try {
    const response = await request("/api/auth/me", {
      headers: authHeaders(),
    });

    if (!response.ok) {
      clearStoredToken();
      return null;
    }

    return (await response.json()) as AuthUser;
  } catch {
    clearStoredToken();
    return null;
  }
}

export async function logoutRequest() {
  const token = readStoredToken();
  if (token) {
    await request("/api/auth/logout", {
      method: "POST",
      headers: authHeaders(),
    }).catch(() => undefined);
  }
  clearStoredToken();
}
