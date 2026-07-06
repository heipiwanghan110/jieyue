import { flushPromises, mount } from "@vue/test-utils";

import { beforeEach, describe, expect, it, vi } from "vitest";

import CommissionPage from "./CommissionPage.vue";

const sampleReport = {
  orderMonth: "2026-06",
  orderMonthFrom: "2026-06",
  orderMonthTo: "2026-06",
  totalInvoicedAmount: 286000,
  totalCommission: 18600,
  details: [
    {
      assignee: "王伟昭",
      salesGroup: "JY",
      orderCount: 3,
      orderAmount: 286000,
      invoicedAmount: 98600,
      commissionAmount: 2958,
    },
  ],
};

function mockJsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 409,
    json: async () => payload,
  });
}

describe("提成结算页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
  });

  it("按下单月份展示报表", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(sampleReport));

    const wrapper = mount(CommissionPage);
    await flushPromises();

    expect(wrapper.get('[data-test="commission-order-month"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="commission-details-table"]').text()).toContain("王伟昭");
    expect(wrapper.get('[data-test="commission-details-table"]').text()).toContain("JY");
    expect(wrapper.get('[data-test="commission-total-commission"]').text()).toContain("18,600");
  });

  it("切换下单月份会重新查询", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(sampleReport))
      .mockResolvedValueOnce(mockJsonResponse({
        ...sampleReport,
        orderMonth: "2026-05",
        details: [],
        totalCommission: 0,
      }));

    const wrapper = mount(CommissionPage);
    await flushPromises();

    await wrapper.get('[data-test="commission-order-month"]').setValue("2026-05");
    await flushPromises();

    expect(fetch.mock.calls.some((call) => String(call[0]).includes("monthFrom=2026-05"))).toBe(true);
  });

  it("受控模式下使用父级月份且不显示月份选择器", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(sampleReport));

    const wrapper = mount(CommissionPage, {
      props: { orderMonth: "2026-06" },
    });
    await flushPromises();

    expect(wrapper.find('[data-test="commission-order-month"]').exists()).toBe(false);
    expect(fetch.mock.calls.some((call) => String(call[0]).includes("monthFrom=2026-06"))).toBe(true);
  });

  it("可导出报表", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(sampleReport))
      .mockResolvedValueOnce({
        ok: true,
        blob: async () => new Blob(["xlsx"]),
      });

    const wrapper = mount(CommissionPage);
    await flushPromises();

    await wrapper.get('[data-test="commission-export-button"]').trigger("click");
    await flushPromises();

    expect(String(fetch.mock.calls[1][0])).toContain("/api/commission/report/export?");
  });
});
