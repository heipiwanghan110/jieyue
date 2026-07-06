import { describe, expect, it } from "vitest";
import { calculateOrderAmounts, taxInclusiveAmount } from "./pricing";

describe("pricing", () => {
  it("calculates sales and cost totals from unit price and quantity", () => {
    const result = calculateOrderAmounts({
      quantity: 10,
      salesPrice: 145,
      costPrice: 120,
    });
    expect(result.salesAmount).toBe(1450);
    expect(result.costAmount).toBe(1200);
    expect(result.grossProfit).toBe(250);
  });

  it("applies 113% tax multiplier to untaxed amounts", () => {
    expect(taxInclusiveAmount(100)).toBe(113);
    const result = calculateOrderAmounts({
      quantity: 10,
      salesPrice: 145,
      costPrice: 120,
    });
    expect(result.salesPriceInTax).toBe(163.85);
    expect(result.salesAmountInTax).toBe(1638.5);
    expect(result.costPriceInTax).toBe(135.6);
    expect(result.costAmountInTax).toBe(1356);
    expect(result.grossProfitInTax).toBe(282.5);
  });

  it("leaves derived fields empty when unit price is missing", () => {
    const salesOnly = calculateOrderAmounts({ quantity: 5, salesPrice: 145 });
    expect(salesOnly.salesAmount).toBe(725);
    expect(salesOnly.costAmount).toBeNull();
    expect(salesOnly.grossProfit).toBeNull();

    const costOnly = calculateOrderAmounts({ quantity: 5, costPrice: 120 });
    expect(costOnly.costAmount).toBe(600);
    expect(costOnly.salesAmount).toBeNull();
    expect(costOnly.grossProfit).toBeNull();

    const quantityOnly = calculateOrderAmounts({ quantity: 5 });
    expect(quantityOnly.salesAmount).toBeNull();
    expect(quantityOnly.costAmount).toBeNull();
  });
});
