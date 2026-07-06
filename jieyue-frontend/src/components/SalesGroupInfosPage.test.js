import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { showConfirm } from "../lib/confirm";
import SalesGroupInfosPage from "./SalesGroupInfosPage.vue";

vi.mock("../lib/confirm", () => ({
  showConfirm: vi.fn(() => Promise.resolve(true)),
}));

const sampleItem = {
  id: 1,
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

function mockJsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 409,
    json: async () => payload,
  });
}

function pagedResponse(content) {
  return {
    content,
    page: 0,
    size: 10,
    totalElements: content.length,
    totalPages: content.length > 0 ? 1 : 0,
  };
}

describe("销售组信息页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    showConfirm.mockResolvedValue(true);
  });

  it("按 Excel 台账样式展示销售组信息", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleItem])));

    const wrapper = mount(SalesGroupInfosPage);
    await flushPromises();

    const table = wrapper.get('[data-test="sales-group-info-table"]');
    expect(table.text()).toContain("JY");
    expect(table.text()).toContain("抬头：广州捷粤科技有限公司");
    expect(table.text()).toContain("收货人信息：钟智超，电话：13250554286");
    expect(table.text()).toContain("危明");
    expect(table.text()).toContain("王伟昭");
    expect(table.text()).toContain("公司资料");
    expect(table.text()).toContain("仓库/送货");
  });

  it("可新增销售组信息", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([])))
      .mockResolvedValueOnce(mockJsonResponse(sampleItem))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleItem])));

    const wrapper = mount(SalesGroupInfosPage);
    await flushPromises();

    await wrapper.get('[data-test="sales-group-info-create-button"]').trigger("click");
    await wrapper.get('[data-test="sales-group-info-form-short-name"]').setValue("JY");
    await wrapper.get('[data-test="sales-group-info-form-invoice-profile"]').setValue("抬头：广州捷粤科技有限公司\n税号：9144010130464979XP");
    await wrapper.get('[data-test="sales-group-info-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls.some((call) => call[0] === "/api/sales-group-infos" && call[1]?.method === "POST")).toBe(true);
  });

  it("可删除销售组信息", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleItem])))
      .mockResolvedValueOnce({ ok: true, status: 204 })
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([])));

    const wrapper = mount(SalesGroupInfosPage);
    await flushPromises();

    await wrapper.get('[data-test="sales-group-info-delete-1"]').trigger("click");
    await flushPromises();

    expect(fetch.mock.calls.some((call) => call[0] === "/api/sales-group-infos/1" && call[1]?.method === "DELETE")).toBe(true);
  });

  it("新增或编辑时隐藏下方列表", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleItem])));

    const wrapper = mount(SalesGroupInfosPage);
    await flushPromises();

    expect(wrapper.find('[data-test="sales-group-info-table"]').exists()).toBe(true);

    await wrapper.get('[data-test="sales-group-info-create-button"]').trigger("click");
    expect(wrapper.find('[data-test="sales-group-info-table"]').exists()).toBe(false);
    expect(wrapper.find('[data-test="sales-group-info-form"]').exists()).toBe(true);

    await wrapper.get(".sales-group-form-card .ghost-action").trigger("click");
    await flushPromises();
    expect(wrapper.find('[data-test="sales-group-info-table"]').exists()).toBe(true);

    await wrapper.get('[data-test="sales-group-info-edit-1"]').trigger("click");
    expect(wrapper.find('[data-test="sales-group-info-table"]').exists()).toBe(false);
    expect(wrapper.find('[data-test="sales-group-info-form"]').exists()).toBe(true);
  });
});
