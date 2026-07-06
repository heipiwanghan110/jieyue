import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { showConfirm } from "../lib/confirm";
import CustomersPage from "./CustomersPage.vue";

vi.mock("../lib/confirm", () => ({
  showConfirm: vi.fn(() => Promise.resolve(true)),
}));

const sampleCustomers = [
  {
    id: 1,
    customerCode: "S000017506",
    customerName: "乐金化学（广州）",
    aliases: ["LG Chem GZ"],
    department: "FSPM MRO",
    orderer: "方君玉",
    procurementContact: "李采购",
    contactAddress: "广州市黄埔区科学城",
    contactPerson: "张经理",
    status: "ACTIVE",
    statusLabel: "正常",
    remarks: "",
  },
  {
    id: 2,
    customerCode: "CSOT-MRO",
    customerName: "广州华星光电",
    aliases: [],
    department: "大型LCD M生产Team",
    orderer: "陈荣煊",
    procurementContact: "赵采购",
    contactAddress: "广州市黄埔区科学城",
    contactPerson: "张经理",
    status: "ACTIVE",
    statusLabel: "正常",
    remarks: "",
  },
];

function mockJsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 409,
    json: async () => payload,
  });
}

function pagedResponse(content, overrides = {}) {
  return {
    content,
    page: 0,
    size: 10,
    totalElements: content.length,
    totalPages: content.length > 0 ? 1 : 0,
    ...overrides,
  };
}

describe("客户基础资料页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    showConfirm.mockResolvedValue(true);
  });

  it("进入页面后展示客户列表", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleCustomers)));

    const wrapper = mount(CustomersPage);
    await flushPromises();

    expect(wrapper.get('[data-test="customer-table"]').text()).toContain("乐金化学（广州）");
    expect(wrapper.text()).toContain("广州华星光电");
  });

  it("可按客户名称查询", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleCustomers)))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleCustomers[1]])));

    const wrapper = mount(CustomersPage);
    await flushPromises();

    await wrapper.get('[data-test="customer-search-name"]').setValue("华星");
    await flushPromises();
    await wrapper.get(".filters").trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toContain("/api/customers");
    expect(fetch.mock.calls[1][0]).toContain("name=");
    expect(wrapper.text()).toContain("广州华星光电");
    expect(wrapper.text()).not.toContain("乐金化学（广州）");
  });

  it("可新增客户资料", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([])))
      .mockResolvedValueOnce(
        mockJsonResponse({
          id: 3,
          customerCode: "NEW-001",
          customerName: "新客户有限公司",
          aliases: ["新客户"],
          department: "采购部",
          orderer: "王五",
          procurementContact: "赵六",
          contactAddress: "深圳市南山区科技园",
          contactPerson: "王联系人",
          status: "ACTIVE",
          statusLabel: "正常",
          remarks: "测试备注",
        }),
      )
      .mockResolvedValueOnce(
        mockJsonResponse(
          pagedResponse([
            {
              id: 3,
              customerCode: "NEW-001",
              customerName: "新客户有限公司",
              aliases: ["新客户"],
              department: "采购部",
              orderer: "王五",
              procurementContact: "赵六",
              contactAddress: "深圳市南山区科技园",
          contactPerson: "王联系人",
              status: "ACTIVE",
              statusLabel: "正常",
              remarks: "测试备注",
            },
          ]),
        ),
      );

    const wrapper = mount(CustomersPage);
    await flushPromises();

    await wrapper.get('[data-test="customer-create-button"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="customer-form-code"]').setValue("NEW-001");
    await wrapper.get('[data-test="customer-form-name"]').setValue("新客户有限公司");
    await wrapper.get('[data-test="customer-form-aliases"]').setValue("新客户");
    await wrapper.get('[data-test="customer-form-department"]').setValue("采购部");
    await wrapper.get('[data-test="customer-form-orderer"]').setValue("王五");
    await wrapper.get('[data-test="customer-form-procurement"]').setValue("赵六");
    await wrapper.get('[data-test="customer-form-contact-address"]').setValue("深圳市南山区科技园");
    await wrapper.get('[data-test="customer-form-contact-person"]').setValue("王联系人");
    await wrapper.get('[data-test="customer-form-remarks"]').setValue("测试备注");
    await wrapper.get('[data-test="customer-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "POST" });
    expect(wrapper.text()).toContain("新客户有限公司");
  });

  it("可编辑已有客户", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleCustomers)))
      .mockResolvedValueOnce(
        mockJsonResponse({
          ...sampleCustomers[0],
          customerName: "乐金化学（广州）-已更新",
          status: "DISABLED",
          statusLabel: "停用",
        }),
      )
      .mockResolvedValueOnce(
        mockJsonResponse(
          pagedResponse([
            {
              ...sampleCustomers[0],
              customerName: "乐金化学（广州）-已更新",
              status: "DISABLED",
              statusLabel: "停用",
            },
            sampleCustomers[1],
          ]),
        ),
      );

    const wrapper = mount(CustomersPage);
    await flushPromises();

    await wrapper.get('[data-test="customer-edit-1"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="customer-form-name"]').setValue("乐金化学（广州）-已更新");
    await wrapper.get('[data-test="customer-form-status"]').setValue("DISABLED");
    await wrapper.get('[data-test="customer-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toBe("/api/customers/1");
    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "PUT" });
    expect(wrapper.text()).toContain("乐金化学（广州）-已更新");
    expect(wrapper.text()).toContain("停用");
  });

  it("可批量删除选中的客户", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleCustomers)))
      .mockResolvedValueOnce(mockJsonResponse({}))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleCustomers[1]])));

    const wrapper = mount(CustomersPage);
    await flushPromises();

    await wrapper.get('[data-test="customer-select-1"]').setValue(true);
    expect(wrapper.get('[data-test="customer-delete-selected"]').attributes("disabled")).toBeUndefined();

    await wrapper.get('[data-test="customer-delete-selected"]').trigger("click");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toBe("/api/customers");
    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "DELETE" });
    expect(JSON.parse(fetch.mock.calls[1][1].body)).toEqual({ ids: [1] });
    expect(wrapper.text()).not.toContain("乐金化学（广州）");
  });
});
