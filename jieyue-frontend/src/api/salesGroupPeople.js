import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

export async function fetchSalesGroupPeople({ salesGroup = "", personName = "", page = 0, size = 10 } = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (salesGroup.trim()) {
    params.set("salesGroup", salesGroup.trim());
  }
  if (personName.trim()) {
    params.set("personName", personName.trim());
  }

  const response = await request(`/api/sales-group-people?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载销售组人员信息失败");
  }

  return response.json();
}

export async function createSalesGroupPerson(payload) {
  const response = await request("/api/sales-group-people", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "新增销售组人员信息失败");
  }

  return response.json();
}

export async function updateSalesGroupPerson(id, payload) {
  const response = await request(`/api/sales-group-people/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新销售组人员信息失败");
  }

  return response.json();
}

export async function deleteSalesGroupPeople(ids) {
  const response = await request("/api/sales-group-people", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseError(response, "删除销售组人员信息失败");
  }
}
