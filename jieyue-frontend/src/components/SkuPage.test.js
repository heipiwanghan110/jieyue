import { flushPromises, mount } from "@vue/test-utils";
import { nextTick } from "vue";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { showConfirm } from "../lib/confirm";
import SkuPage from "./SkuPage.vue";

vi.mock("../lib/confirm", () => ({
  showConfirm: vi.fn(() => Promise.resolve(true)),
}));

const sampleSkus = [
  {
    id: 1,
    customerPartNo: "4214474015-10",
    productId: "10257270",
    customerDescription: "胶带",
    productName: "DOUBLE TAPE",
    model: "1250;卷",
    brand: "3M",
    unit: "卷",
    commissionPersonnel: "王伟昭",
    salesCount: 12,
    salesUntaxedTotal: 1740,
    operationTime: "2026-06-22T09:15:30",
    commissionRates: [
      { beneficiary: "王伟昭", rate: 0.1, sortOrder: 1 },
    ],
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

describe("SKU资料页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    showConfirm.mockResolvedValue(true);
  });

  it("进入页面后展示SKU列表及提成标签", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    const wrapper = mount(SkuPage);
    await flushPromises();

    const table = wrapper.get('[data-test="sku-table"]');
    expect(table.text()).toContain("DOUBLE TAPE");
    expect(table.text()).toContain("10257270");
    expect(table.text()).toContain("销售提成人员");
    expect(wrapper.find(".commission-tag-name").text()).toContain("王伟昭");
    expect(wrapper.find(".commission-tag-rate").text()).toContain("10%");
    expect(wrapper.find('[data-test="sku-col-resizer-customerPartNo"]').exists()).toBe(true);
    expect(wrapper.find('[data-test="sku-search-customer"]').exists()).toBe(false);
    expect(wrapper.find('[data-test="sku-import-requires-customer"]').exists()).toBe(false);
  });

  it("长文本单元格可点击查看完整内容", async () => {
    const longDescription = "这是一段很长的客户描述".repeat(3);
    fetch.mockResolvedValueOnce(
      mockJsonResponse(
        pagedResponse([
          {
            ...sampleSkus[0],
            customerDescription: longDescription,
          },
        ]),
      ),
    );

    const wrapper = mount(SkuPage);
    await flushPromises();

    await wrapper.get('[data-test="sku-cell-customer-description-1"]').trigger("click");
    expect(wrapper.get('[data-test="sku-cell-detail-modal"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="sku-cell-detail-content"]').text()).toBe(longDescription);

    await wrapper.get('[data-test="sku-cell-detail-close"]').trigger("click");
    expect(wrapper.find('[data-test="sku-cell-detail-modal"]').exists()).toBe(false);
  });

  it("拖动表头可调整列宽", async () => {
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    const wrapper = mount(SkuPage);
    await flushPromises();

    const resizer = wrapper.get('[data-test="sku-col-resizer-model"]').element;
    resizer.dispatchEvent(new MouseEvent("mousedown", { clientX: 100, bubbles: true }));
    document.dispatchEvent(new MouseEvent("mousemove", { clientX: 160 }));
    document.dispatchEvent(new MouseEvent("mouseup"));
    await nextTick();

    const modelCol = wrapper.find('[data-test="sku-table"] colgroup col:nth-child(6)');
    expect(modelCol.attributes("style")).toContain("width: 240px");
  });

  it("可按商品名称、型号、品牌查询", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    const wrapper = mount(SkuPage);
    await flushPromises();

    await wrapper.get('[data-test="sku-search-product-name"]').setValue("DOUBLE");
    await wrapper.get('[data-test="sku-search-model"]').setValue("1250");
    await wrapper.get('[data-test="sku-search-brand"]').setValue("3M");
    await wrapper.get(".filters").trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toContain("productName=DOUBLE");
    expect(fetch.mock.calls[1][0]).toContain("model=1250");
    expect(fetch.mock.calls[1][0]).toContain("brand=3M");
  });

  it("可按商品ID查询", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    const wrapper = mount(SkuPage);
    await flushPromises();

    await wrapper.get('[data-test="sku-search-product-id"]').setValue("10257270");
    await wrapper.get(".filters").trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toContain("/api/skus");
    expect(fetch.mock.calls[1][0]).toContain("productId=");
    expect(fetch.mock.calls[1][0]).not.toContain("customerId=");
  });

  it("可勾选SKU并删除选中数据", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(mockJsonResponse({}))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([])));

    const wrapper = mount(SkuPage);
    await flushPromises();

    expect(wrapper.get('[data-test="sku-delete-selected"]').attributes("disabled")).toBeDefined();
    await wrapper.get('[data-test="sku-select-1"]').setValue(true);
    expect(wrapper.get('[data-test="sku-delete-selected"]').attributes("disabled")).toBeUndefined();

    await wrapper.get('[data-test="sku-delete-selected"]').trigger("click");
    await flushPromises();

    expect(fetch.mock.calls[1][0]).toBe("/api/skus");
    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "DELETE" });
    expect(JSON.parse(fetch.mock.calls[1][1].body)).toEqual({ ids: [1] });
    expect(wrapper.get('[data-test="sku-import-message"]').text()).toContain("已删除 1 条SKU");
  });

  it("取消删除确认时不发起删除请求", async () => {
    showConfirm.mockResolvedValueOnce(false);
    fetch.mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    const wrapper = mount(SkuPage);
    await flushPromises();

    await wrapper.get('[data-test="sku-select-1"]').setValue(true);
    await wrapper.get('[data-test="sku-delete-selected"]').trigger("click");
    await flushPromises();

    expect(fetch).toHaveBeenCalledTimes(1);
  });

  it("可新增SKU且不提交客户和统计字段", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse([])))
      .mockResolvedValueOnce(
        mockJsonResponse({
          id: 2,
          customerPartNo: "NEW-PART",
          productId: "NEW-ID",
          customerDescription: "新描述",
          productName: "新商品",
          model: "",
          brand: "",
          unit: "个",
          commissionPersonnel: "",
          salesCount: 0,
          salesUntaxedTotal: null,
          commissionRates: [],
        }),
      )
      .mockResolvedValueOnce(
        mockJsonResponse(
          pagedResponse([
            {
              id: 2,
              customerPartNo: "NEW-PART",
              productId: "NEW-ID",
              customerDescription: "新描述",
              productName: "新商品",
              model: "",
              brand: "",
              unit: "个",
              commissionPersonnel: "",
              salesCount: 0,
              salesUntaxedTotal: null,
              commissionRates: [],
            },
          ]),
        ),
      );

    const wrapper = mount(SkuPage);
    await flushPromises();

    await wrapper.get('[data-test="sku-create-button"]').trigger("click");
    await flushPromises();
    expect(wrapper.get('[data-test="sku-form-main-row"]').findAll("label")).toHaveLength(3);
    expect(wrapper.get('[data-test="sku-form-description-row"]').classes()).toContain("span-2");
    expect(wrapper.get('[data-test="sku-form-spec-row"]').findAll("label")).toHaveLength(3);
    expect(wrapper.find('[data-test="sku-form-sales-count"]').exists()).toBe(false);
    expect(wrapper.find('[data-test="sku-form-sales-untaxed-total"]').exists()).toBe(false);
    expect(wrapper.get('[data-test="sku-form-sales-count-value"]').text()).toBe("0");
    await wrapper.get('[data-test="sku-form-product-id"]').setValue("NEW-ID");
    await wrapper.get('[data-test="sku-form-name"]').setValue("新商品");
    await wrapper.get('[data-test="sku-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[1][1]).toMatchObject({ method: "POST" });
    const payload = JSON.parse(fetch.mock.calls[1][1].body);
    expect(payload).not.toHaveProperty("customerId");
    expect(payload).not.toHaveProperty("salesCount");
    expect(payload).not.toHaveProperty("salesUntaxedTotal");
    expect(wrapper.text()).toContain("新商品");
  });

  it("编辑表单与列表展示提成比例一致且无浮点尾差", async () => {
    fetch.mockResolvedValueOnce(
      mockJsonResponse(
        pagedResponse([
          {
            ...sampleSkus[0],
            commissionRates: [{ beneficiary: "王伟昭", rate: 0.011, sortOrder: 1 }],
          },
        ]),
      ),
    );

    const wrapper = mount(SkuPage);
    await flushPromises();

    expect(wrapper.find(".commission-tag-rate").text()).toBe("1.1%");

    await wrapper.get('[data-test="sku-edit-1"]').trigger("click");
    expect(wrapper.get('[data-test="sku-commission-rate-0"]').element.value).toBe("1.1");
  });

  it("可用动态列表编辑最多10条提成人员", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(mockJsonResponse(sampleSkus[0]))
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    const wrapper = mount(SkuPage);
    await flushPromises();

    await wrapper.get('[data-test="sku-edit-1"]').trigger("click");
    expect(wrapper.get('[data-test="sku-commission-beneficiary-0"]').element.value).toBe("王伟昭");
    expect(wrapper.get('[data-test="sku-form-sales-count-value"]').text()).toBe("12");
    expect(wrapper.get('[data-test="sku-form-sales-untaxed-total-value"]').text()).toBe("1740");

    await wrapper.get('[data-test="sku-commission-add"]').trigger("click");
    await wrapper.get('[data-test="sku-commission-beneficiary-1"]').setValue("方君玮");
    await wrapper.get('[data-test="sku-commission-rate-1"]').setValue("2.35");

    for (let index = 0; index < 8; index += 1) {
      await wrapper.get('[data-test="sku-commission-add"]').trigger("click");
    }
    expect(wrapper.get('[data-test="sku-commission-add"]').attributes("disabled")).toBeDefined();

    await wrapper.get('[data-test="sku-commission-remove-2"]').trigger("click");
    expect(wrapper.get('[data-test="sku-commission-add"]').attributes("disabled")).toBeUndefined();

    await wrapper.get('[data-test="sku-form"]').trigger("submit.prevent");
    await flushPromises();

    const payload = JSON.parse(fetch.mock.calls[1][1].body);
    expect(payload).not.toHaveProperty("customerId");
    expect(payload).not.toHaveProperty("salesCount");
    expect(payload).not.toHaveProperty("salesUntaxedTotal");
    expect(payload.commissionRates).toEqual([
      { beneficiary: "王伟昭", rate: 0.1, sortOrder: 1 },
      { beneficiary: "方君玮", rate: 0.0235, sortOrder: 2 },
    ]);
  });

  it("可直接触发导入SKU且不提交客户", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(
        mockJsonResponse({
          id: 10,
          batchNo: "B001",
          successCount: 2,
          failCount: 0,
        }),
      )
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    sessionStorage.setItem("jieyue_auth_token", "test-token");
    const wrapper = mount(SkuPage);
    await flushPromises();

    expect(wrapper.get('[data-test="sku-import-button"]').attributes("disabled")).toBeUndefined();
    const file = new File(["test"], "skus.xlsx", { type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" });
    const input = wrapper.get('[data-test="sku-import-file"]').element;
    Object.defineProperty(input, "files", { value: [file] });

    await wrapper.get('[data-test="sku-import-button"]').trigger("click");
    await input.dispatchEvent(new Event("change"));
    await flushPromises();

    const importCall = fetch.mock.calls.find((call) => call[0] === "/api/skus/import");
    expect(importCall).toBeTruthy();
    expect(importCall[1].headers.get("Authorization")).toBe("Bearer test-token");
    expect(Array.from(importCall[1].body.keys())).toEqual(["file"]);
    expect(wrapper.get('[data-test="sku-import-message"]').text()).toContain("成功 2 条");
  });

  it("导入失败行在页面直接展示错误明细", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(
        mockJsonResponse({
          id: 11,
          batchNo: "B002",
          successCount: 1,
          failCount: 1,
          createdAt: "2026-06-22T09:30:15",
          errors: [
            {
              rowNum: 3,
              field: "商品型号",
              rawValue: "TOOLONG",
              message: "商品型号长度不能超过256个字符",
            },
          ],
        }),
      )
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    sessionStorage.setItem("jieyue_auth_token", "test-token");
    const wrapper = mount(SkuPage);
    await flushPromises();

    const file = new File(["test"], "skus.xlsx", { type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" });
    const input = wrapper.get('[data-test="sku-import-file"]').element;
    Object.defineProperty(input, "files", { value: [file] });
    await input.dispatchEvent(new Event("change"));
    await flushPromises();

    expect(wrapper.get('[data-test="sku-import-errors"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="sku-import-errors"]').text()).toContain("2026-06-22 09:30:15");
    expect(wrapper.get('[data-test="sku-import-error-message-0"]').text()).toContain("...");
    expect(wrapper.get('[data-test="sku-import-errors"]').text()).not.toContain("商品型号长度不能超过256个字符");

    await wrapper.get('[data-test="sku-import-error-message-0"]').trigger("click");
    expect(wrapper.get('[data-test="sku-cell-detail-content"]').text()).toContain("商品型号长度不能超过256个字符");

    await wrapper.get('[data-test="sku-import-errors-confirm"]').trigger("click");
    expect(wrapper.find('[data-test="sku-import-errors"]').exists()).toBe(false);
  });

  it("导入错误超过5条时仅展示5行并提供更多入口", async () => {
    const errors = Array.from({ length: 7 }, (_, index) => ({
      rowNum: index + 2,
      field: "商品型号",
      rawValue: `RAW-${index}`,
      message: `错误信息-${index}`,
    }));

    fetch
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)))
      .mockResolvedValueOnce(
        mockJsonResponse({
          id: 12,
          batchNo: "B003",
          successCount: 0,
          failCount: 7,
          createdAt: "2026-06-22T10:00:00",
          errors,
        }),
      )
      .mockResolvedValueOnce(mockJsonResponse(pagedResponse(sampleSkus)));

    sessionStorage.setItem("jieyue_auth_token", "test-token");
    const wrapper = mount(SkuPage);
    await flushPromises();

    const file = new File(["test"], "skus.xlsx", { type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" });
    const input = wrapper.get('[data-test="sku-import-file"]').element;
    Object.defineProperty(input, "files", { value: [file] });
    await input.dispatchEvent(new Event("change"));
    await flushPromises();

    expect(wrapper.findAll('[data-test="sku-import-errors"] tbody tr')).toHaveLength(5);
    expect(wrapper.get('[data-test="sku-import-errors-more"]').text()).toContain("...更多");
    expect(wrapper.get('[data-test="sku-import-errors-more"]').text()).toContain("还有 2 条");

    await wrapper.get('[data-test="sku-import-errors-more"]').trigger("click");
    expect(wrapper.findAll('[data-test="sku-import-errors-all-modal"] tbody tr')).toHaveLength(7);
  });
});
