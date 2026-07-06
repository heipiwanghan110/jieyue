export function validateDeliveryNoteSalesGroup(lines) {
  if (!lines?.length) {
    return { ok: false, message: "没有可打印的订单行数据" };
  }

  const groups = new Set();
  for (const line of lines) {
    const group = String(line.salesGroup ?? "").trim();
    if (!group) {
      return { ok: false, message: "订单行缺少采购组，无法打印送货单" };
    }
    groups.add(group);
  }

  if (groups.size > 1) {
    return { ok: false, message: "选择的数据采购组不同，不允许打印送货单" };
  }

  return { ok: true, salesGroup: [...groups][0] };
}
