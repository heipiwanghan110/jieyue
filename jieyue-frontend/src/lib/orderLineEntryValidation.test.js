import { describe, expect, it } from "vitest";
import { validateOrderLineEntry } from "./orderLineEntryValidation";

const validForm = () => ({
  customerId: "1",
  salesGroup: "JY",
  orderDate: "2026-06-02",
  poNo1: "PO-001",
  poNo2: "",
  poNo3: "",
  quantity: 5,
  selectedSkuId: "10",
});

describe("validateOrderLineEntry", () => {
  it("passes when required fields are present", () => {
    expect(validateOrderLineEntry(validForm())).toEqual({ ok: true });
  });

  it("requires customer", () => {
    const result = validateOrderLineEntry({ ...validForm(), customerId: "" });
    expect(result.ok).toBe(false);
    expect(result.message).toContain("客户");
    expect(result.tab).toBe("customer");
  });

  it("requires sales group", () => {
    const result = validateOrderLineEntry({ ...validForm(), salesGroup: "" });
    expect(result.ok).toBe(false);
    expect(result.message).toContain("采购组");
    expect(result.tab).toBe("basic");
  });

  it("requires at least one PO number", () => {
    const result = validateOrderLineEntry({
      ...validForm(),
      poNo1: "",
      poNo2: " ",
      poNo3: "",
    });
    expect(result.ok).toBe(false);
    expect(result.message).toContain("PO编号");
    expect(result.tab).toBe("basic");
  });

  it("requires matched SKU", () => {
    const result = validateOrderLineEntry({ ...validForm(), selectedSkuId: "" });
    expect(result.ok).toBe(false);
    expect(result.message).toContain("SKU");
    expect(result.tab).toBe("sku");
  });
});
