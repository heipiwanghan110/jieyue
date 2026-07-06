import { apiRequest, apiUploadRequest, authHeaders, ensureAuthToken, parseApiError } from "./http";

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

function timestampFilename() {
  const date = new Date();
  const pad = (value) => String(value).padStart(2, "0");
  return [
    date.getFullYear(),
    pad(date.getMonth() + 1),
    pad(date.getDate()),
    pad(date.getHours()),
    pad(date.getMinutes()),
    pad(date.getSeconds()),
  ].join("");
}

export async function fetchOrderLines({
  page = 0,
  size = 10,
  customerId = "",
  orderNo = "",
  productId = "",
  productName = "",
  model = "",
  brand = "",
  status = "",
  invoiceCompletionStatus = "",
  orderDateFrom = "",
  orderDateTo = "",
  invoiceDateFrom = "",
  invoiceDateTo = "",
  advancedConditions = [],
} = {}) {
  const params = new URLSearchParams();
  params.set("page", String(page));
  params.set("size", String(size));
  if (customerId) {
    params.set("customerId", String(customerId));
  }
  if (orderNo.trim()) {
    params.set("orderNo", orderNo.trim());
  }
  if (productId.trim()) {
    params.set("productId", productId.trim());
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
  if (status) {
    params.set("status", status);
  }
  if (invoiceCompletionStatus) {
    params.set("invoiceCompletionStatus", invoiceCompletionStatus);
  }
  if (orderDateFrom) {
    params.set("orderDateFrom", orderDateFrom);
  }
  if (orderDateTo) {
    params.set("orderDateTo", orderDateTo);
  }
  if (invoiceDateFrom) {
    params.set("invoiceDateFrom", invoiceDateFrom);
  }
  if (invoiceDateTo) {
    params.set("invoiceDateTo", invoiceDateTo);
  }
  if (advancedConditions.length) {
    params.set("advancedConditions", JSON.stringify(advancedConditions));
  }

  const response = await request(`/api/orders/lines?${params.toString()}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载订单行失败");
  }

  return response.json();
}

export async function getOrderLine(id) {
  const response = await request(`/api/orders/lines/${id}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载订单行详情失败");
  }

  return response.json();
}

export async function createOrderLine(payload) {
  const response = await request("/api/orders/lines", {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "录入订单行失败");
  }

  return response.json();
}

export async function updateOrderLine(id, payload) {
  const response = await request(`/api/orders/lines/${id}`, {
    method: "PUT",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });

  if (!response.ok) {
    await parseError(response, "更新订单行失败");
  }

  return response.json();
}

export async function updateOrderStatus(id, status) {
  const response = await request(`/api/orders/lines/${id}/status`, {
    method: "POST",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ status }),
  });

  if (!response.ok) {
    await parseError(response, "更新订单状态失败");
  }

  return response.json();
}

export async function fetchOrderLogs(id) {
  const response = await request(`/api/orders/lines/${id}/logs`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载操作日志失败");
  }

  return response.json();
}

export async function fetchAttachments(lineId) {
  const response = await request(`/api/orders/lines/${lineId}/attachments`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载附件失败");
  }

  return response.json();
}

export async function uploadAttachment(lineId, file) {
  const formData = new FormData();
  formData.append("file", file);

  const response = await request(`/api/orders/lines/${lineId}/attachments`, {
    method: "POST",
    headers: authHeaders(),
    body: formData,
  });

  if (!response.ok) {
    await parseError(response, "上传附件失败");
  }

  return response.json();
}

export async function downloadAttachment(lineId, attachmentId, filename) {
  await downloadBlob(
    `/api/orders/lines/${lineId}/attachments/${attachmentId}/download`,
    filename || "attachment",
  );
}

export async function deleteAttachment(lineId, attachmentId) {
  const response = await request(`/api/orders/lines/${lineId}/attachments/${attachmentId}`, {
    method: "DELETE",
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "删除附件失败");
  }
}

export async function deleteOrderLines(ids) {
  const response = await request("/api/orders/lines", {
    method: "DELETE",
    headers: authHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify({ ids }),
  });

  if (!response.ok) {
    await parseError(response, "删除订单行失败");
  }
}

export async function importOrders(file) {
  ensureAuthToken("导入订单");
  const formData = new FormData();
  formData.append("file", file);

  const response = await apiUploadRequest("/api/orders/import", {
    method: "POST",
    body: formData,
  });

  if (!response.ok) {
    await parseError(response, "导入订单失败");
  }

  return response.json();
}

export async function downloadOrderTemplate() {
  await downloadBlob("/api/orders/import/template", "订单导入标准模板.xlsx");
}

export async function exportOrderLines({
  customerId = "",
  orderNo = "",
  productId = "",
  productName = "",
  model = "",
  brand = "",
  status = "",
  invoiceCompletionStatus = "",
  orderDateFrom = "",
  orderDateTo = "",
  invoiceDateFrom = "",
  invoiceDateTo = "",
  advancedConditions = [],
  ids = [],
} = {}) {
  const query = orderLineSelectionQuery({
    customerId,
    orderNo,
    productId,
    productName,
    model,
    brand,
    status,
    invoiceCompletionStatus,
    orderDateFrom,
    orderDateTo,
    invoiceDateFrom,
    invoiceDateTo,
    advancedConditions,
    ids,
  });
  await downloadBlob(`/api/orders/lines/export${query ? `?${query}` : ""}`, `${timestampFilename()}.xlsx`);
}

export async function printDeliveryNote({
  customerId = "",
  orderNo = "",
  productId = "",
  productName = "",
  model = "",
  brand = "",
  status = "",
  invoiceCompletionStatus = "",
  orderDateFrom = "",
  orderDateTo = "",
  invoiceDateFrom = "",
  invoiceDateTo = "",
  advancedConditions = [],
  ids = [],
} = {}) {
  const query = orderLineSelectionQuery({
    customerId,
    orderNo,
    productId,
    productName,
    model,
    brand,
    status,
    invoiceCompletionStatus,
    orderDateFrom,
    orderDateTo,
    invoiceDateFrom,
    invoiceDateTo,
    advancedConditions,
    ids,
  });
  await downloadBlob(`/api/orders/lines/delivery-note${query ? `?${query}` : ""}`, `送货单${timestampFilename()}.xlsx`);
}

function orderLineSelectionQuery({
  customerId = "",
  orderNo = "",
  productId = "",
  productName = "",
  model = "",
  brand = "",
  status = "",
  invoiceCompletionStatus = "",
  orderDateFrom = "",
  orderDateTo = "",
  invoiceDateFrom = "",
  invoiceDateTo = "",
  advancedConditions = [],
  ids = [],
} = {}) {
  const params = new URLSearchParams();
  if (ids.length) {
    for (const id of ids) {
      params.append("ids", String(id));
    }
  } else {
    if (customerId) {
      params.set("customerId", String(customerId));
    }
    if (orderNo.trim()) {
      params.set("orderNo", orderNo.trim());
    }
    if (productId.trim()) {
      params.set("productId", productId.trim());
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
    if (status) {
      params.set("status", status);
    }
    if (invoiceCompletionStatus) {
      params.set("invoiceCompletionStatus", invoiceCompletionStatus);
    }
    if (orderDateFrom) {
      params.set("orderDateFrom", orderDateFrom);
    }
    if (orderDateTo) {
      params.set("orderDateTo", orderDateTo);
    }
    if (invoiceDateFrom) {
      params.set("invoiceDateFrom", invoiceDateFrom);
    }
    if (invoiceDateTo) {
      params.set("invoiceDateTo", invoiceDateTo);
    }
    if (advancedConditions.length) {
      params.set("advancedConditions", JSON.stringify(advancedConditions));
    }
  }

  return params.toString();
}
