import { describe, expect, it } from "vitest";
import {
  collectSalesGroupPeople,
  formatDeliveryProfile,
  formatInvoiceProfile,
  formToPayload,
  itemToForm,
  parseDeliveryProfile,
  parseInvoiceProfile,
} from "./salesGroupInfoFormat";

describe("salesGroupInfoFormat", () => {
  const sample = {
    companyShortName: "JY",
    invoiceTitle: "广州捷粤科技有限公司",
    invoiceTaxNo: "9144010130464979XP",
    invoiceAddress: "广州市黄埔区果园一路2号A栋302室",
    invoicePhone: "020-89858706",
    invoiceBankName: "上海浦东发展银行广州分行",
    invoiceBankAccount: "82010154740011006",
    deliveryRecipient: "钟智超",
    deliveryPhone: "13250554286",
    deliveryAddress: "广州市黄埔区果园一路2号A栋302房",
    groupLeader: "危明，王越",
    groupMembers: ["王伟昭", "刘家宝", "陈燕", "谭子文"],
    warehouseContact: "钟智超",
  };

  it("formats invoice and delivery blocks like excel", () => {
    expect(formatInvoiceProfile(sample)).toContain("抬头：广州捷粤科技有限公司");
    expect(formatInvoiceProfile(sample)).toContain("税号：9144010130464979XP");
    expect(formatDeliveryProfile(sample)).toContain("收货人信息：钟智超，电话：13250554286");
    expect(formatDeliveryProfile(sample)).toContain("广州市黄埔区果园一路2号A栋302房");
  });

  it("round-trips form payload", () => {
    const form = itemToForm(sample);
    const payload = formToPayload(form);
    expect(payload.companyShortName).toBe("JY");
    expect(payload.invoiceTitle).toBe(sample.invoiceTitle);
    expect(payload.groupLeader).toBe("危明，王越");
    expect(payload.groupMembers).toEqual(sample.groupMembers);
  });

  it("parses invoice profile text", () => {
    const parsed = parseInvoiceProfile(`抬头：测试公司
税号：123456
单位地址：广州
电话：020-12345678
开户银行：工行
银行账户：6222`);
    expect(parsed.invoiceTitle).toBe("测试公司");
    expect(parsed.invoiceBankAccount).toBe("6222");
  });

  it("parses delivery profile text", () => {
    const parsed = parseDeliveryProfile(`收货人信息：张三，电话：13800138000
广州市天河区`);
    expect(parsed.deliveryRecipient).toBe("张三");
    expect(parsed.deliveryPhone).toBe("13800138000");
    expect(parsed.deliveryAddress).toBe("广州市天河区");
  });

  it("collects deduplicated people for user display names", () => {
    const names = collectSalesGroupPeople({
      groupLeader: "危明，王越",
      groupMembers: ["王伟昭", "危明", "刘家宝"],
      warehouseContact: "钟智超\n王越",
    });
    expect(names).toEqual(["危明", "王越", "王伟昭", "刘家宝", "钟智超"]);
  });
});
