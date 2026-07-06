import { flushPromises, mount } from "@vue/test-utils";
import { describe, expect, it } from "vitest";
import OrderLinesLinkedFilter from "./OrderLinesLinkedFilter.vue";

const customers = [
  { id: 1, customerName: "广州华星光电" },
];

const statusOptions = [
  { value: "", label: "全部" },
  { value: "ORDERED", label: "已订货" },
];

const invoiceCompletionOptions = [
  { value: "", label: "全部" },
  { value: "已完成", label: "已完成" },
];

function mountFilter(filtersOverrides = {}) {
  const filters = {
    customerId: "",
    orderNo: "",
    productId: "",
    productName: "",
    model: "",
    brand: "",
    status: "",
    invoiceCompletionStatus: "",
    orderDateFrom: "",
    orderDateTo: "",
    invoiceDateFrom: "",
    invoiceDateTo: "",
    ...filtersOverrides,
  };

  return mount(OrderLinesLinkedFilter, {
    props: {
      filters,
      customers,
      statusOptions,
      invoiceCompletionOptions,
    },
  });
}

describe("OrderLinesLinkedFilter", () => {
  it("默认展示请选择与禁用占位输入框", async () => {
    const wrapper = mountFilter();
    const dimension = wrapper.get('[data-test="orders-search-dimension"]');
    expect(dimension.element.value).toBe("");

    const placeholder = wrapper.get('[data-test="orders-search-placeholder"]');
    expect(placeholder.attributes("disabled")).toBeDefined();
    expect(placeholder.attributes("placeholder")).toBe("请先选择查询条件");
  });

  it("切换维度后展示对应输入控件", async () => {
    const wrapper = mountFilter();
    await wrapper.get('[data-test="orders-search-dimension"]').setValue("customerId");
    expect(wrapper.get('[data-test="orders-search-customer"]').exists()).toBe(true);

    await wrapper.get('[data-test="orders-search-dimension"]').setValue("orderNo");
    expect(wrapper.get('[data-test="orders-search-po"]').exists()).toBe(true);

    await wrapper.get('[data-test="orders-search-dimension"]').setValue("productName");
    expect(wrapper.get('[data-test="orders-search-product-name"]').exists()).toBe(true);

    await wrapper.get('[data-test="orders-search-dimension"]').setValue("orderDate");
    expect(wrapper.get('[data-test="orders-search-order-date-from"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="orders-search-order-date-to"]').exists()).toBe(true);
  });

  it("展示已选条件标签", async () => {
    const wrapper = mountFilter({
      customerId: "1",
      orderNo: "PO-001",
    });
    await flushPromises();

    const tags = wrapper.get('[data-test="orders-active-filters"]');
    expect(tags.text()).toContain("客户：广州华星光电");
    expect(tags.text()).toContain("PO 号：PO-001");
  });

  it("点击重置会清空维度并触发 reset 事件", async () => {
    const wrapper = mountFilter({ orderNo: "PO-001" });
    await wrapper.get('[data-test="orders-search-dimension"]').setValue("orderNo");
    await wrapper.get('[data-test="orders-reset-button"]').trigger("click");

    expect(wrapper.emitted("reset")).toBeTruthy();
    expect(wrapper.get('[data-test="orders-search-dimension"]').element.value).toBe("");
    expect(wrapper.get('[data-test="orders-search-placeholder"]').exists()).toBe(true);
  });
});
