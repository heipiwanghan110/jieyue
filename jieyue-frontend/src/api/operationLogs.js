import { apiRequest, authHeaders, parseApiError } from "./http";

async function request(url, options = {}) {
  return apiRequest(url, options);
}

async function parseError(response, fallback) {
  return parseApiError(response, fallback);
}

function buildQuery(params) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value).trim() !== "") {
      search.set(key, String(value).trim());
    }
  });
  const query = search.toString();
  return query ? `?${query}` : "";
}

const DEFAULT_MODULE_OPTIONS = [
  { value: "", label: "全部模块" },
  { value: "ORDER_LINE", label: "订单行台账" },
  { value: "IMPORT_BATCH", label: "导入批次" },
  { value: "CUSTOMER", label: "客户基础资料" },
  { value: "SUPPLIER", label: "供应商资料" },
  { value: "SKU", label: "SKU资料" },
  { value: "SALES_GROUP_INFO", label: "销售组信息" },
  { value: "USER", label: "用户管理" },
];

const DEFAULT_ACTION_OPTIONS = [
  { value: "", label: "全部操作" },
  { value: "CREATE", label: "新增" },
  { value: "UPDATE", label: "编辑" },
  { value: "IMPORT", label: "导入" },
  { value: "DELETE", label: "删除" },
  { value: "STATUS", label: "状态变更" },
  { value: "CALCULATE", label: "计算" },
];

export async function fetchOperationLogs(filters = {}) {
  const response = await request(`/api/operation-logs${buildQuery(filters)}`, {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载操作日志失败");
  }

  return response.json();
}

export async function fetchOperationLogFilterOptions() {
  const response = await request("/api/operation-logs/filter-options", {
    headers: authHeaders(),
  });

  if (!response.ok) {
    await parseError(response, "加载操作日志筛选项失败");
  }

  const payload = await response.json();
  return {
    moduleOptions: [{ value: "", label: "全部模块" }, ...(payload.modules ?? [])],
    actionOptions: [{ value: "", label: "全部操作" }, ...(payload.actions ?? [])],
  };
}

export const OPERATION_ENTITY_OPTIONS = DEFAULT_MODULE_OPTIONS;
export const OPERATION_ACTION_OPTIONS = DEFAULT_ACTION_OPTIONS;
