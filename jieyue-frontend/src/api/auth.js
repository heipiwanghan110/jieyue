import {
  apiRequest,
  authHeaders,
  clearStoredToken,
  parseApiError,
  readStoredToken,
  storeToken,
} from "./http";

export { clearStoredToken, storeToken };

async function request(url, options = {}) {
  return apiRequest(url, options);
}

export async function login(username, password) {
  const response = await request("/api/auth/login", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (!response.ok) {
    await parseApiError(response, "用户名或密码错误，请检查后重试");
  }

  const user = await response.json();
  storeToken(user.token);
  return user;
}

export async function fetchCurrentUser() {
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

    return response.json();
  } catch {
    clearStoredToken();
    return null;
  }
}

export async function logout() {
  const token = readStoredToken();
  if (token) {
    await request("/api/auth/logout", {
      method: "POST",
      headers: authHeaders(),
    }).catch(() => undefined);
  }
  clearStoredToken();
}
