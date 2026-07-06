import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

export async function fetchCustomers({ name = "", code = "", page = 0, size = 10 } = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (name.trim()) {
    params.set("name", name.trim());
  }
  if (code.trim()) {
    params.set("code", code.trim());
  }

  const response = await request(`/api/customers?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载客户列表失败");
  }

  return response.json();
}

export async function fetchCustomerOptions() {
  const response = await request("/api/customers/selectable", {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载客户选项失败");
  }

  return response.json();
}

export async function createCustomer(payload) {
  const response = await request("/api/customers", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "新增客户失败");
  }

  return response.json();
}

export async function updateCustomer(id, payload) {
  const response = await request(`/api/customers/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新客户失败");
  }

  return response.json();
}

export async function deleteCustomers(ids) {
  const response = await request("/api/customers", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseError(response, "删除客户失败");
  }
}
