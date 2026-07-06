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



export async function fetchCommissionReport({ month, monthFrom, monthTo } = {}) {

  const response = await request(withMonthRangeQuery("/api/commission/report", { month, monthFrom, monthTo }), {

    headers: authHeaders(),

  });



  if (!response.ok) {

    await parseError(response, "加载提成报表失败");

  }



  return response.json();

}



export async function exportCommissionReport({ month, monthFrom, monthTo } = {}) {

  const label = formatMonthRangeLabel({ month, monthFrom, monthTo });

  await downloadBlob(

    withMonthRangeQuery("/api/commission/report/export", { month, monthFrom, monthTo }),

    `commission-report-${label}.xlsx`,

  );

}

