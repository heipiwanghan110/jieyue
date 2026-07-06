function hasText(value) {
  return Boolean(String(value ?? "").trim());
}

function hasAnyPo(form) {
  return hasText(form.poNo1) || hasText(form.poNo2) || hasText(form.poNo3);
}

export function validateOrderLineEntry(form) {
  if (!form.customerId) {
    return { ok: false, message: "请选择客户", tab: "customer" };
  }
  if (!hasText(form.salesGroup)) {
    return { ok: false, message: "请选择采购组", tab: "basic" };
  }
  if (!form.orderDate) {
    return { ok: false, message: "下单日期为必填项", tab: "basic" };
  }
  if (!hasAnyPo(form)) {
    return { ok: false, message: "PO编号1、PO编号2、PO编号3至少填写一项", tab: "basic" };
  }
  if (!form.quantity || Number(form.quantity) <= 0) {
    return { ok: false, message: "订单数量必须大于 0", tab: "basic" };
  }
  if (!form.selectedSkuId) {
    return { ok: false, message: "请选择或匹配有效的SKU商品资料", tab: "sku" };
  }
  return { ok: true };
}
