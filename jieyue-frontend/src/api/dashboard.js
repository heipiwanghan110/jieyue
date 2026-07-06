import { apiRequest, authHeaders, parseApiError } from "./http";



async function request(url, options = {}) {

  return apiRequest(url, options);

}



async function parseError(response, fallback) {

  return parseApiError(response, fallback);

}



function withMonthRangeQuery(path, { month, monthFrom, monthTo } = {}) {

  const params = new URLSearchParams();

  if (monthFrom && monthTo) {

    params.set("monthFrom", monthFrom);

    params.set("monthTo", monthTo);

  } else if (month) {

    params.set("month", month);

  }

  const query = params.toString();

  return query ? `${path}?${query}` : path;

}



function formatMonthRangeLabel({ month, monthFrom, monthTo } = {}) {

  if (monthFrom && monthTo) {

    return monthFrom === monthTo ? monthFrom : `${monthFrom}~${monthTo}`;

  }

  return month || new Date().toISOString().slice(0, 7);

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



export async function fetchDashboardSummary({ month, monthFrom, monthTo } = {}) {

  const response = await request(withMonthRangeQuery("/api/dashboard/summary", { month, monthFrom, monthTo }), {

    headers: authHeaders(),

  });



  if (!response.ok) {

    await parseError(response, "加载首页数据失败");

  }



  return response.json();

}



export async function exportSalesGroupDashboardStatistics({ month, monthFrom, monthTo } = {}) {

  const label = formatMonthRangeLabel({ month, monthFrom, monthTo });

  await downloadBlob(

    withMonthRangeQuery("/api/dashboard/sales-groups/export", { month, monthFrom, monthTo }),

    `销售组维度统计-${label}.xlsx`,

  );

}



export async function updateSalesGroupDashboardExpenses(salesGroup, payload, { month, monthFrom, monthTo } = {}) {

  const response = await request(

    withMonthRangeQuery(`/api/dashboard/sales-groups/${encodeURIComponent(salesGroup)}/expenses`, { month, monthFrom, monthTo }),

    {

      method: "PUT",

      headers: authHeaders({ "Content-Type": "application/json" }),

      body: JSON.stringify(payload),

    },

  );



  if (!response.ok) {

    await parseError(response, "保存销售组费用失败");

  }



  return response.json();

}

