import { describe, expect, it } from "vitest";
import { formatOrderLinePoLabel } from "./orderLinePoLabel";

describe("formatOrderLinePoLabel", () => {
  it("joins PO numbers with hyphen", () => {
    expect(formatOrderLinePoLabel({
      id: 1,
      poNo1: "4214474015",
      poNo2: "10",
      poNo3: "A",
    })).toBe("4214474015-10-A");
  });

  it("falls back to line id when PO numbers are empty", () => {
    expect(formatOrderLinePoLabel({ id: 9, poNo1: "", poNo2: null, poNo3: "" })).toBe("订单行#9");
  });
});
