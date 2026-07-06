import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

export async function fetchUsers({
  username = "",
  displayName = "",
  salesGroup = "",
  page = 0,
  size = 10,
} = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (username.trim()) {
    params.set("username", username.trim());
  }
  if (displayName.trim()) {
    params.set("displayName", displayName.trim());
  }
  if (salesGroup.trim()) {
    params.set("salesGroup", salesGroup.trim());
  }

  const response = await request(`/api/users?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载用户列表失败");
  }

  return response.json();
}

export async function createUser(payload) {
  const response = await request("/api/users", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "新增用户失败");
  }

  return response.json();
}

export async function revealUserPassword(id, adminPassword) {
  const response = await request(`/api/users/${id}/reveal-password`, {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ adminPassword }),
  });

  if (!response.ok) {
    await parseError(response, "查看密码失败");
  }

  return response.json();
}

export async function updateUser(id, payload) {
  const response = await request(`/api/users/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新用户失败");
  }

  return response.json();
}

export async function updateUserStatus(id, enabled) {
  const response = await request(`/api/users/${id}/status`, {
    method: "PATCH",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ enabled }),
  });

  if (!response.ok) {
    await parseError(response, enabled ? "启用用户失败" : "禁用用户失败");
  }

  return response.json();
}
