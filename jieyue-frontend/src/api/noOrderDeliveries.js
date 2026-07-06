import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

async function downloadBlob(url, filename) {
  const response = await request(url, { headers: authHeaders() });
  if (!response.ok) {
    await parseError(response, "下载失败");
  }
  const blob = await response.blob();
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = filename;
  link.click();
  URL.revokeObjectURL(link.href);
}

export async function fetchNoOrderDeliveries({
  page = 0,
  size = 10,
  customerId = "",
  productId = "",
  status = "",
} = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (customerId) {
    params.set("customerId", String(customerId));
  }
  if (productId.trim()) {
    params.set("productId", productId.trim());
  }
  if (status.trim()) {
    params.set("status", status.trim());
  }

  const response = await request(`/api/no-order-deliveries?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载无订单送货记录失败");
  }

  return response.json();
}

export async function getNoOrderDelivery(id) {
  const response = await request(`/api/no-order-deliveries/${id}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载无订单送货记录详情失败");
  }

  return response.json();
}

export async function createNoOrderDelivery(payload) {
  const response = await request("/api/no-order-deliveries", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "录入无订单送货记录失败");
  }

  return response.json();
}

export async function updateNoOrderDelivery(id, payload) {
  const response = await request(`/api/no-order-deliveries/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新无订单送货记录失败");
  }

  return response.json();
}

export async function deleteNoOrderDeliveries(ids) {
  const response = await request("/api/no-order-deliveries", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseError(response, "删除无订单送货记录失败");
  }
}

export async function printNoOrderDeliveryNote({
  customerId = "",
  productId = "",
  status = "",
  ids = [],
} = {}) {
  const params = new URLSearchParams();
  if (ids.length) {
    ids.forEach((id) => params.append("ids", String(id)));
  } else {
    if (customerId) {
      params.set("customerId", String(customerId));
    }
    if (productId.trim()) {
      params.set("productId", productId.trim());
    }
    if (status.trim()) {
      params.set("status", status.trim());
    }
  }
  const query = params.toString();
  await downloadBlob(`/api/no-order-deliveries/delivery-note${query ? `?${query}` : ""}`, "送货单.xlsx");
}
