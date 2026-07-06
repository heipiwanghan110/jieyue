/**
 * SKU 提成比例：后端存小数（如 0.011 = 1.1%），前端展示为百分比。
 * 使用整数运算避免 0.011 * 100 → 1.099999… 的浮点误差。
 */

export function decimalRateToPercent(rate) {
  if (rate == null || rate === "") {
    return null;
  }
  const num = Number(rate);
  if (Number.isNaN(num)) {
    return null;
  }
  // 小数最多 4 位 → 百分比最多 2 位
  return Math.round(num * 10000) / 100;
}

export function formatPercentNumber(percent) {
  if (percent == null) {
    return "";
  }
  return percent.toFixed(2).replace(/\.?0+$/, "");
}

/** 编辑表单输入框中的百分比文本（无 % 后缀） */
export function formatCommissionRateInput(rate) {
  const percent = decimalRateToPercent(rate);
  if (percent == null) {
    return "";
  }
  return formatPercentNumber(percent);
}

/** 列表/标签展示：如 1.1% */
export function formatCommissionRateLabel(rate) {
  const percent = decimalRateToPercent(rate);
  if (percent == null) {
    return "—";
  }
  return `${formatPercentNumber(percent)}%`;
}

/** 表单提交：百分比 → 小数值（最多两位小数） */
export function parseCommissionRatePercent(value) {
  if (value == null || value === "") {
    return null;
  }
  const trimmed = String(value).trim();
  if (!trimmed) {
    return null;
  }
  if (!/^\d+(\.\d{1,2})?$/.test(trimmed)) {
    return null;
  }
  const percent = Number(trimmed);
  if (Number.isNaN(percent) || percent < 0 || percent > 100) {
    return null;
  }
  return Math.round(percent * 100) / 10000;
}

export function isValidCommissionRatePercentInput(value) {
  if (value == null || value === "") {
    return true;
  }
  const trimmed = String(value).trim();
  if (!trimmed) {
    return true;
  }
  return /^\d+(\.\d{1,2})?$/.test(trimmed) && parseCommissionRatePercent(trimmed) != null;
}

export function commissionTagLabel(item) {
  const name = item?.beneficiary || "未命名";
  return `${name} ${formatCommissionRateLabel(item?.rate)}`;
}
