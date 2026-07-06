import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

export async function fetchSuppliers({ name = "", contact = "", page = 0, size = 10 } = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (name.trim()) {
    params.set("name", name.trim());
  }
  if (contact.trim()) {
    params.set("contact", contact.trim());
  }

  const response = await request(`/api/suppliers?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载供应商列表失败");
  }

  return response.json();
}

export async function fetchSupplierOptions() {
  const response = await request("/api/suppliers/selectable", {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载供应商选项失败");
  }

  return response.json();
}

export async function createSupplier(payload) {
  const response = await request("/api/suppliers", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "新增供应商失败");
  }

  return response.json();
}

export async function updateSupplier(id, payload) {
  const response = await request(`/api/suppliers/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新供应商失败");
  }

  return response.json();
}

export async function deleteSuppliers(ids) {
  const response = await request("/api/suppliers", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseError(response, "删除供应商失败");
  }
}
