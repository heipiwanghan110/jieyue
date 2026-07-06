export const DEFAULT_TAX_RATE = 0.13;

export function roundAmount(value) {
  if (value == null || Number.isNaN(value)) {
    return null;
  }
  return Math.round(value * 10000) / 10000;
}

export function taxInclusiveAmount(amount, taxRate = DEFAULT_TAX_RATE) {
  if (amount == null || amount === "") {
    return null;
  }
  const num = Number(amount);
  if (Number.isNaN(num)) {
    return null;
  }
  return roundAmount(num * (1 + taxRate));
}

export function calculateOrderAmounts({ quantity, salesPrice, costPrice, taxRate = DEFAULT_TAX_RATE }) {
  const qty = quantity != null && quantity !== "" ? Number(quantity) : null;
  const sales = salesPrice != null && salesPrice !== "" ? Number(salesPrice) : null;
  const cost = costPrice != null && costPrice !== "" ? Number(costPrice) : null;

  let salesAmount = null;
  let salesPriceInTax = null;
  let salesAmountInTax = null;
  if (sales != null && !Number.isNaN(sales)) {
    salesPriceInTax = taxInclusiveAmount(sales, taxRate);
    if (qty != null && !Number.isNaN(qty)) {
      salesAmount = roundAmount(qty * sales);
      salesAmountInTax = taxInclusiveAmount(salesAmount, taxRate);
    }
  }

  let costAmount = null;
  let costPriceInTax = null;
  let costAmountInTax = null;
  if (cost != null && !Number.isNaN(cost)) {
    costPriceInTax = taxInclusiveAmount(cost, taxRate);
    if (qty != null && !Number.isNaN(qty)) {
      costAmount = roundAmount(qty * cost);
      costAmountInTax = taxInclusiveAmount(costAmount, taxRate);
    }
  }

  let grossProfit = null;
  let grossProfitInTax = null;
  if (salesAmount != null && costAmount != null) {
    grossProfit = roundAmount(salesAmount - costAmount);
    grossProfitInTax = roundAmount(salesAmountInTax - costAmountInTax);
  }

  return {
    salesAmount,
    salesPriceInTax,
    salesAmountInTax,
    costAmount,
    costPriceInTax,
    costAmountInTax,
    grossProfit,
    grossProfitInTax,
  };
}

export function formatAmountPreview(value) {
  return value == null ? "" : String(value);
}
