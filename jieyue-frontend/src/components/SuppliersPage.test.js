import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { showConfirm } from "../lib/confirm";
import SuppliersPage from "./SuppliersPage.vue";

vi.mock("../lib/confirm", () => ({
  showConfirm: vi.fn(() => Promise.resolve(true)),
}));

const sampleSuppliers = [
  {
    id: 1,
    supplierName: "广州唯奇电源",
    contactPerson: "李工",
    contactInfo: "13800002198",
    mainCategory: "电源适配器",
    status: "ACTIVE",
    statusLabel: "正常",
    remarks: "常用供应商",
  },
  {
    id: 2,
    supplierName: "深圳酷博科",
    contactPerson: "王经理",
    contactInfo: "18600007780",
    mainCategory: "维修服务",
    status: "PENDING",
    statusLabel: "待确认",
    remarks: "需上传合同",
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

describe("供应商资料页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    showConfirm.mockResolvedValue(true);
  });

  it("进入页面后展示供应商列表", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSuppliers)));

    const wrapper = mount(SuppliersPage);
    await flushPromises();

    expect(wrapper.get('[data-test="supplier-table"]').text()).toContain("广州唯奇电源");
    expect(wrapper.text()).toContain("深圳酷博科");
    expect(wrapper.text()).toContain("待确认");
  });

  it("可按供应商名称和联系人查询", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSuppliers)))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleSuppliers[1]])));

    const wrapper = mount(SuppliersPage);
    await flushPromises();

    await wrapper.get('[data-test="supplier-search-contact"]').setValue("王经理");
    await flushPromises();
    await wrapper.get(".filters").trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toContain("/api/suppliers");
    expect(fetch.mock.calls[1][0]).toContain("contact=");
    expect(wrapper.text()).toContain("深圳酷博科");
    expect(wrapper.text()).not.toContain("广州唯奇电源");
  });

  it("可新增供应商资料", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([])))
      .mockResolvedValueOnce(
        mockJsonResponse({
          id: 3,
          supplierName: "祺希贸易",
          contactPerson: "周小姐",
          contactInfo: "020-8888821",
          mainCategory: "气动元件",
          status: "ACTIVE",
          statusLabel: "正常",
          remarks: "成本价稳定",
        }),
      )
      .mockResolvedValueOnce(
        mockJsonResponse(
          pagedResponse([
            {
              id: 3,
              supplierName: "祺希贸易",
              contactPerson: "周小姐",
              contactInfo: "020-8888821",
              mainCategory: "气动元件",
              status: "ACTIVE",
              statusLabel: "正常",
              remarks: "成本价稳定",
            },
          ]),
        ),
      );

    const wrapper = mount(SuppliersPage);
    await flushPromises();

    await wrapper.get('[data-test="supplier-create-button"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="supplier-form-name"]').setValue("祺希贸易");
    await wrapper.get('[data-test="supplier-form-contact"]').setValue("周小姐");
    await wrapper.get('[data-test="supplier-form-contact-info"]').setValue("020-8888821");
    await wrapper.get('[data-test="supplier-form-category"]').setValue("气动元件");
    await wrapper.get('[data-test="supplier-form-remarks"]').setValue("成本价稳定");
    await wrapper.get('[data-test="supplier-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "POST" });
    expect(wrapper.text()).toContain("祺希贸易");
  });

  it("可编辑已有供应商", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSuppliers)))
      .mockResolvedValueOnce(
        mockJsonResponse({
          ...sampleSuppliers[0],
          supplierName: "广州唯奇电源（已更新）",
          status: "DISABLED",
          statusLabel: "停用",
        }),
      )
      .mockResolvedValueOnce(
        mockJsonResponse(
          pagedResponse([
            {
              ...sampleSuppliers[0],
              supplierName: "广州唯奇电源（已更新）",
              status: "DISABLED",
              statusLabel: "停用",
            },
            sampleSuppliers[1],
          ]),
        ),
      );

    const wrapper = mount(SuppliersPage);
    await flushPromises();

    await wrapper.get('[data-test="supplier-edit-1"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="supplier-form-name"]').setValue("广州唯奇电源（已更新）");
    await wrapper.get('[data-test="supplier-form-status"]').setValue("DISABLED");
    await wrapper.get('[data-test="supplier-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toBe("/api/suppliers/1");
    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "PUT" });
    expect(wrapper.text()).toContain("广州唯奇电源（已更新）");
    expect(wrapper.text()).toContain("停用");
  });

  it("可批量删除选中的供应商", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSuppliers)))
      .mockResolvedValueOnce(mockJsonResponse({}))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([sampleSuppliers[1]])));

    const wrapper = mount(SuppliersPage);
    await flushPromises();

    await wrapper.get('[data-test="supplier-select-1"]').setValue(true);
    expect(wrapper.get('[data-test="supplier-delete-selected"]').attributes("disabled")).toBeUndefined();

    await wrapper.get('[data-test="supplier-delete-selected"]').trigger("click");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toBe("/api/suppliers");
    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "DELETE" });
    expect(JSON.parse(fetch.mock.calls[1][1].body)).toEqual({ ids: [1] });
    expect(wrapper.text()).not.toContain("广州唯奇电源");
  });
});
