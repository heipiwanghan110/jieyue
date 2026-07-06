import { apiRequest, apiUploadRequest, authHeaders, parseApiError } from "./http";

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

export async function fetchInvoiceInfos({
  page = 0,
  size = 10,
  orderNo = "",
  productId = "",
  productName = "",
  status = "",
  recordDateFrom = "",
  recordDateTo = "",
  advancedConditions = [],
} = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (orderNo.trim()) {
    params.set("orderNo", orderNo.trim());
  }
  if (productId.trim()) {
    params.set("productId", productId.trim());
  }
  if (productName.trim()) {
    params.set("productName", productName.trim());
  }
  if (status.trim()) {
    params.set("status", status.trim());
  }
  if (recordDateFrom.trim()) {
    params.set("recordDateFrom", recordDateFrom.trim());
  }
  if (recordDateTo.trim()) {
    params.set("recordDateTo", recordDateTo.trim());
  }
  if (advancedConditions.length) {
    params.set("advancedConditions", JSON.stringify(advancedConditions));
  }

  const response = await request(`/api/invoice-infos?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseApiError(response, "加载开票信息失败");
  }

  return response.json();
}

export async function getInvoiceInfo(id) {
  const response = await request(`/api/invoice-infos/${id}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseApiError(response, "加载开票信息详情失败");
  }

  return response.json();
}

export async function createInvoiceInfo(payload) {
  const response = await request("/api/invoice-infos", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseApiError(response, "录入开票信息失败");
  }

  return response.json();
}

export async function updateInvoiceInfo(id, payload) {
  const response = await request(`/api/invoice-infos/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseApiError(response, "更新开票信息失败");
  }

  return response.json();
}

export async function cancelInvoiceInfo(id) {
  const response = await request(`/api/invoice-infos/${id}/cancel`, {
    method: "POST",
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseApiError(response, "取消开票失败");
  }

  return response.json();
}

export async function deleteInvoiceInfos(ids) {
  const response = await request("/api/invoice-infos", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseApiError(response, "删除开票信息失败");
  }
}

export async function downloadInvoiceInfoTemplate() {
  await downloadBlob("/api/invoice-infos/import/template", "开票信息导入模板.xlsx");
}

export async function importInvoiceInfos(file) {
  const formData = new FormData();
  formData.append("file", file);

  const response = await apiUploadRequest("/api/invoice-infos/import", {
    method: "POST",
    body: formData,
  });

  if (!response.ok) {
    await parseApiError(response, "导入开票信息失败");
  }

  return response.json();
}

export async function downloadInvoiceInfoErrors(batchId) {
  await downloadBlob(`/api/invoice-infos/import/${batchId}/errors`, "开票信息导入错误明细.xlsx");
}

export async function exportInvoiceInfos({
  orderNo = "",
  productId = "",
  productName = "",
  status = "",
  recordDateFrom = "",
  recordDateTo = "",
  advancedConditions = [],
  ids = [],
} = {}) {
  const params = new URLSearchParams();
  if (orderNo.trim()) {
    params.set("orderNo", orderNo.trim());
  }
  if (productId.trim()) {
    params.set("productId", productId.trim());
  }
  if (productName.trim()) {
    params.set("productName", productName.trim());
  }
  if (status.trim()) {
    params.set("status", status.trim());
  }
  if (recordDateFrom.trim()) {
    params.set("recordDateFrom", recordDateFrom.trim());
  }
  if (recordDateTo.trim()) {
    params.set("recordDateTo", recordDateTo.trim());
  }
  if (advancedConditions.length) {
    params.set("advancedConditions", JSON.stringify(advancedConditions));
  }
  if (ids.length) {
    params.set("ids", ids.join(","));
  }
  const query = params.toString();
  await downloadBlob(`/api/invoice-infos/export${query ? `?${query}` : ""}`, "开票信息导出.xlsx");
}
