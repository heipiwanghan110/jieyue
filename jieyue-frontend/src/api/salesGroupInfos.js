import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

export async function fetchSalesGroupInfos({ companyShortName = "", groupLeader = "", page = 0, size = 10 } = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (companyShortName.trim()) {
    params.set("companyShortName", companyShortName.trim());
  }
  if (groupLeader.trim()) {
    params.set("groupLeader", groupLeader.trim());
  }

  const response = await request(`/api/sales-group-infos?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载销售组信息失败");
  }

  return response.json();
}

export async function createSalesGroupInfo(payload) {
  const response = await request("/api/sales-group-infos", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "新增销售组信息失败");
  }

  return response.json();
}

export async function updateSalesGroupInfo(id, payload) {
  const response = await request(`/api/sales-group-infos/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新销售组信息失败");
  }

  return response.json();
}

export async function deleteSalesGroupInfo(id) {
  const response = await request(`/api/sales-group-infos/${id}`, {
    method: "DELETE",
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "删除销售组信息失败");
  }
}
