import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";

import InvoiceInfosPage from "./InvoiceInfosPage.vue";

function mockJsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 400,
    json: async () => payload,
  });
}

function emptyPagedResponse() {
  return {
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  };
}

describe("开票信息录入", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    fetch.mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()));
  });

  it("录入时按未税单价和数量自动计算含税金额", async () => {
    const wrapper = mount(InvoiceInfosPage);
    await flushPromises();

    await wrapper.get('[data-test="invoice-info-create-button"]').trigger("click");
    await wrapper.get('[data-test="invoice-info-sales-price"]').setValue("100");
    await wrapper.get('[data-test="invoice-info-quantity"]').setValue("2");
    await flushPromises();

    expect(wrapper.get('[data-test="invoice-info-sales-price-tax-inclusive"]').element.value).toBe("113");
    expect(wrapper.get('[data-test="invoice-info-sales-amount"]').element.value).toBe("200");
    expect(wrapper.get('[data-test="invoice-info-sales-amount-tax-inclusive"]').element.value).toBe("226");
  });
});
