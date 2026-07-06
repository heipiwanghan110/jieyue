export function formatOrderLinePoLabel(line) {
  const label = [line?.poNo1, line?.poNo2, line?.poNo3]
    .map((value) => (value == null ? "" : String(value).trim()))
    .filter(Boolean)
    .join("-");
  if (label) {
    return label;
  }
  if (line?.id != null) {
    return `订单行#${line.id}`;
  }
  return "未填写PO";
}
