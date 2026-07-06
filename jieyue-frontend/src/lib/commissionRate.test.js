import { describe, expect, it } from "vitest";
import {
  commissionTagLabel,
  decimalRateToPercent,
  formatCommissionRateInput,
  formatCommissionRateLabel,
  isValidCommissionRatePercentInput,
  parseCommissionRatePercent,
} from "./commissionRate";

describe("commissionRate", () => {
  it("converts decimal rate to percent without float artifacts", () => {
    expect(decimalRateToPercent(0.011)).toBe(1.1);
    expect(decimalRateToPercent(0.1)).toBe(10);
    expect(decimalRateToPercent(0.0111)).toBe(1.11);
  });

  it("formats label and input consistently", () => {
    expect(formatCommissionRateLabel(0.011)).toBe("1.1%");
    expect(formatCommissionRateInput(0.011)).toBe("1.1");
    expect(formatCommissionRateLabel(0.1)).toBe("10%");
    expect(formatCommissionRateInput(0.1)).toBe("10");
  });

  it("parses percent input back to decimal", () => {
    expect(parseCommissionRatePercent("1.1")).toBe(0.011);
    expect(parseCommissionRatePercent("1.25")).toBe(0.0125);
    expect(parseCommissionRatePercent("10")).toBe(0.1);
    expect(parseCommissionRatePercent("10.55")).toBe(0.1055);
    expect(parseCommissionRatePercent("1.255")).toBe(null);
  });

  it("validates percent input with up to two decimals", () => {
    expect(isValidCommissionRatePercentInput("1.25")).toBe(true);
    expect(isValidCommissionRatePercentInput("")).toBe(true);
    expect(isValidCommissionRatePercentInput("1.255")).toBe(false);
    expect(isValidCommissionRatePercentInput("abc")).toBe(false);
  });

  it("builds commission tag text", () => {
    expect(commissionTagLabel({ beneficiary: "王伟昭", rate: 0.011 }))
      .toBe("王伟昭 1.1%");
  });
});
