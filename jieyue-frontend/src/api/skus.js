import { apiRequest, apiUploadRequest, authHeaders, ensureAuthToken, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function downloadBlob(url, filename) {
  const response = await request(url, { headers: authHeaders() });
  if (!response.ok) {
    await parseApiError(response, "下载失败");
  }
  const blob = await response.blob();
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = filename;
  link.click();
  URL.revokeObjectURL(link.href);
}

export async function fetchSkus({
  productId = "",
  partNo = "",
  productName = "",
  model = "",
  brand = "",
  page = 0,
  size = 10,
} = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (productId.trim()) {
    params.set("productId", productId.trim());
  }
  if (partNo.trim()) {
    params.set("partNo", partNo.trim());
  }
  if (productName.trim()) {
    params.set("productName", productName.trim());
  }
  if (model.trim()) {
    params.set("model", model.trim());
  }
  if (brand.trim()) {
    params.set("brand", brand.trim());
  }

  const response = await request(`/api/skus?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseApiError(response, "加载SKU列表失败");
  }

  return response.json();
}

export async function createSku(payload) {
  const response = await request("/api/skus", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseApiError(response, "新增SKU失败");
  }

  return response.json();
}

export async function updateSku(id, payload) {
  const response = await request(`/api/skus/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseApiError(response, "更新SKU失败");
  }

  return response.json();
}

export async function deleteSkus(ids) {
  const response = await request("/api/skus", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseApiError(response, "删除SKU失败");
  }
}

export async function matchSku(payload) {
  const response = await request("/api/skus/match", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseApiError(response, "SKU匹配失败");
  }

  return response.json();
}

export async function downloadSkuTemplate() {
  await downloadBlob("/api/skus/import/template", "SKU导入标准模板.xlsx");
}

export async function importSkus(file) {
  ensureAuthToken("导入SKU");
  const formData = new FormData();
  formData.append("file", file);

  const response = await apiUploadRequest("/api/skus/import", {
    method: "POST",
    body: formData,
  });

  if (!response.ok) {
    await parseApiError(response, "导入SKU失败");
  }

  return response.json();
}

export async function downloadSkuErrors(batchId) {
  await downloadBlob(`/api/skus/import/${batchId}/errors`, "SKU导入错误明细.xlsx");
}
