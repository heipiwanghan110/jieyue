import { describe, expect, it } from "vitest";
import { validateDeliveryNoteSalesGroup } from "./deliveryNote";

describe("validateDeliveryNoteSalesGroup", () => {
  it("要求所有订单行采购组一致", () => {
    expect(validateDeliveryNoteSalesGroup([
      { salesGroup: "JY" },
      { salesGroup: "OTHER" },
    ])).toEqual({
      ok: false,
      message: "选择的数据采购组不同，不允许打印送货单",
    });
  });

  it("采购组一致时通过校验", () => {
    expect(validateDeliveryNoteSalesGroup([
      { salesGroup: "JY" },
      { salesGroup: "JY" },
    ])).toEqual({
      ok: true,
      salesGroup: "JY",
    });
  });
});
