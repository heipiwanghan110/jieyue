import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { showConfirm } from "../lib/confirm";
import AlertDialog from "./AlertDialog.vue";
import OrderLinesPage from "./OrderLinesPage.vue";

vi.mock("../lib/confirm", () => ({
  showConfirm: vi.fn(() => Promise.resolve(true)),
}));

const sampleCustomers = [
  {
    id: 1,
    customerCode: "CSOT",
    customerName: "广州华星光电",
    department: "制造部",
    orderer: "李订购",
    procurementContact: "王采购",
    salesGroup: "JY",
    status: "ACTIVE",
  },
];

const sampleSuppliers = [
  { id: 1, supplierName: "广州唯奇", status: "ACTIVE", statusLabel: "正常" },
];

const sampleSalesGroupInfos = {
  content: [
    {
      id: 1,
      companyShortName: "JY",
      groupLeader: "王伟明",
      groupMembers: ["王伟明"],
    },
  ],
  page: 0,
  size: 200,
  totalElements: 1,
  totalPages: 1,
};

const sampleLine = {
  id: 1,
  orderGroupId: 1,
  customerId: 1,
  customerName: "广州华星光电",
  orderDate: "2025-03-17",
  invoiceDate: null,
  invoiceCompletionStatus: "未开票",
  salesGroup: "JY",
  customerOrderDept: "制造部",
  customerOrderContact: "李订购",
  customerPurchaser: "王采购",
  poNo1: "4214474015",
  poNo2: "10",
  poNo3: null,
  customerPartNo: "4214474015-10",
  productId: "10257270",
  skuCode: "10257270",
  customerDescription: "",
  productName: "DOUBLE TAPE",
  model: "",
  brand: "",
  quantity: 15,
  unit: "卷",
  salesPrice: 145,
  salesAmount: 2175,
  salesPriceInTax: 163.85,
  salesAmountInTax: 2457.75,
  assignee: "王伟明",
  status: "ORDERED",
  statusLabel: "已订货",
  costPrice: 120,
  costAmount: 1800,
  costPriceInTax: 135.6,
  costAmountInTax: 2034,
  attachmentNote: "",
  attachmentCount: 2,
  supplierId: 1,
  supplierName: "广州唯奇",
  supplierContact: "",
  supplierContactInfo: "",
  grossProfitRate: 0.1724,
  commissionRates: [
    { beneficiary: "王伟明", rate: 0.1, sortOrder: 1 },
  ],
  grossProfit: 375,
  grossProfitInTax: 423.75,
  skuId: 1,
  remarks: "",
  invoiceAmount: null,
  taxRate: 0.13,
  settlementStatus: "UNSETTLED",
  settlementStatusLabel: "未结算",
  showSensitiveFields: true,
};

const sampleAttachments = [
  { id: 11, fileName: "合同.pdf" },
  { id: 12, fileName: "送货单.xlsx" },
];

const sampleLine2 = {
  ...sampleLine,
  id: 2,
  poNo1: "8888888888",
  poNo2: "20",
  poNo3: null,
  attachmentCount: 1,
};

const sampleAttachments2 = [
  { id: 21, fileName: "发票.pdf" },
];

function mockJsonResponse(payload, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(payload), {
    status,
    headers: { "Content-Type": "application/json" },
  }));
}

function pagedResponse(content = [sampleLine]) {
  return {
    content,
    page: 0,
    size: 10,
    totalElements: content.length,
    totalPages: content.length ? 1 : 0,
    statusSummary: {
      ordered: content.filter((line) => line.status === "ORDERED").length,
      arrived: content.filter((line) => line.status === "ARRIVED").length,
      shipped: content.filter((line) => line.status === "SHIPPED").length,
    },
  };
}

function pagedResponseWithSummary(content, statusSummary, totalElements = content.length) {
  return {
    content,
    page: 0,
    size: 10,
    totalElements,
    totalPages: totalElements ? 1 : 0,
    statusSummary,
  };
}

function mockApi() {
  global.fetch = vi.fn((url) => {
    const requestUrl = String(url);
    if (requestUrl === "/api/customers/selectable") {
      return mockJsonResponse(sampleCustomers);
    }
    if (requestUrl === "/api/suppliers/selectable") {
      return mockJsonResponse(sampleSuppliers);
    }
    if (requestUrl.startsWith("/api/sales-group-infos")) {
      return mockJsonResponse(sampleSalesGroupInfos);
    }
    if (requestUrl.startsWith("/api/orders/lines?")) {
      return mockJsonResponse(pagedResponse());
    }
    if (requestUrl === "/api/orders/lines/1") {
      return mockJsonResponse(sampleLine);
    }
    if (requestUrl === "/api/orders/lines/1/attachments") {
      return mockJsonResponse(sampleAttachments);
    }
    if (requestUrl === "/api/orders/lines/2/attachments") {
      return mockJsonResponse(sampleAttachments2);
    }
    if (requestUrl === "/api/orders/lines/1/attachments/11") {
      return mockJsonResponse({});
    }
    return mockJsonResponse({});
  });
}

function mountOrderLinesPage({ userRole = "ADMIN" } = {}) {
  return mount({
    components: { OrderLinesPage, AlertDialog },
    template: `<div><OrderLinesPage user-role="${userRole}" /><AlertDialog /></div>`,
  });
}

describe("订单行台账页面", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    showConfirm.mockResolvedValue(true);
    mockApi();
  });

  it("打开详情弹窗时不展示操作日志", async () => {
    const wrapper = mountOrderLinesPage();
    await flushPromises();

    await wrapper.get('[data-test="orders-view-1"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="order-detail-modal"]').exists()).toBe(true);
    expect(wrapper.find('[data-test="order-logs-table"]').exists()).toBe(false);
    expect(fetch.mock.calls.some(([url]) => String(url).includes("/logs"))).toBe(false);
  });

  it("选中一条记录后可以查看并删除附件", async () => {
    const wrapper = mountOrderLinesPage();
    await flushPromises();

    expect(wrapper.get('[data-test="orders-view-attachments-button"]').attributes("disabled")).toBeDefined();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-view-attachments-button"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="orders-attachments-modal"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="orders-attachment-po1-1"]').text()).toBe("4214474015");
    expect(wrapper.get('[data-test="orders-attachment-po2-1"]').text()).toBe("10");
    expect(wrapper.findAll('[data-test="orders-attachment-po1-1"]')).toHaveLength(1);
    expect(wrapper.get('[data-test="orders-attachments-list"]').text()).toContain("合同.pdf");
    expect(wrapper.get('[data-test="orders-attachments-list"]').text()).toContain("送货单.xlsx");

    await wrapper.get('[data-test="orders-attachment-delete-1-11"]').trigger("click");
    await flushPromises();

    const deleteCall = fetch.mock.calls.find(([url, options]) => (
      String(url) === "/api/orders/lines/1/attachments/11" && options?.method === "DELETE"
    ));
    expect(deleteCall).toBeTruthy();
    expect(wrapper.get('[data-test="orders-attachments-list"]').text()).not.toContain("合同.pdf");
    expect(wrapper.get('[data-test="orders-attachments-list"]').text()).toContain("送货单.xlsx");
  });

  it("supports batch viewing attachments in a table grouped by PO fields", async () => {
    global.fetch = vi.fn((url) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponse([sampleLine, sampleLine2]));
      }
      if (requestUrl === "/api/orders/lines/1/attachments") {
        return mockJsonResponse(sampleAttachments);
      }
      if (requestUrl === "/api/orders/lines/2/attachments") {
        return mockJsonResponse(sampleAttachments2);
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage();
    await flushPromises();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-select-2"]').setValue(true);
    expect(wrapper.get('[data-test="orders-view-attachments-button"]').text()).toContain("查看附件(2)");

    await wrapper.get('[data-test="orders-view-attachments-button"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="orders-attachment-row-1-11"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="orders-attachment-row-1-12"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="orders-attachment-row-2-21"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="orders-attachment-po1-1"]').text()).toBe("4214474015");
    expect(wrapper.get('[data-test="orders-attachment-po2-1"]').text()).toBe("10");
    expect(wrapper.findAll('[data-test="orders-attachment-po1-1"]')).toHaveLength(1);
    expect(wrapper.get('[data-test="orders-attachment-po1-2"]').text()).toBe("8888888888");
    expect(wrapper.get('[data-test="orders-attachment-po2-2"]').text()).toBe("20");
    expect(wrapper.findAll('[data-test="orders-attachment-po1-2"]')).toHaveLength(1);
    expect(wrapper.get('[data-test="orders-attachments-list"]').text()).toContain("合同.pdf");
    expect(wrapper.get('[data-test="orders-attachments-list"]').text()).toContain("发票.pdf");
  });

  it("shows attachment count link in ledger when line has attachments", async () => {
    const wrapper = mountOrderLinesPage();
    await flushPromises();

    const link = wrapper.get('[data-test="orders-attachment-link-1"]');
    expect(link.text()).toBe("有2个附件");
    expect(link.classes()).toContain("attachment-count-link");

    await link.trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="orders-attachments-modal"]').exists()).toBe(true);
    const attachmentFetch = fetch.mock.calls.find(([url]) => (
      String(url) === "/api/orders/lines/1/attachments"
    ));
    expect(attachmentFetch).toBeTruthy();
  });

  it("uses filtered status summary instead of current page rows", async () => {
    global.fetch = vi.fn((url) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponseWithSummary(
          [sampleLine],
          { ordered: 7, arrived: 3, shipped: 2 },
          12,
        ));
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage();
    await flushPromises();

    const summaryText = wrapper.get(".order-lines-summary").text();
    expect(summaryText).toContain("共 12 条订单行");
    expect(summaryText).toContain("已订货 7 条");
    expect(summaryText).toContain("已到货 3 条");
    expect(summaryText).toContain("已发货 2 条");
  });

  it("keeps print delivery note button enabled with or without selected rows", async () => {
    const wrapper = mountOrderLinesPage();
    await flushPromises();

    expect(wrapper.get('[data-test="orders-print-delivery-note"]').attributes("disabled")).toBeUndefined();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await flushPromises();

    expect(wrapper.get('[data-test="orders-print-delivery-note"]').attributes("disabled")).toBeUndefined();
  });

  it("shows alert dialog when delivery note validation fails", async () => {
    const mixedGroupLine = {
      ...sampleLine2,
      salesGroup: "OTHER",
    };
    global.fetch = vi.fn((url) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponse([sampleLine, mixedGroupLine]));
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage();
    await flushPromises();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-select-2"]').setValue(true);
    await wrapper.get('[data-test="orders-print-delivery-note"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="app-alert-dialog"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="app-alert-message"]').text()).toBe("选择的数据采购组不同，不允许打印送货单");
    expect(wrapper.find('[data-test="orders-import-message"]').exists()).toBe(false);
  });

  it("可批量取消选中的订单行", async () => {
    global.fetch = vi.fn((url, options = {}) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponse([sampleLine, sampleLine2]));
      }
      if (requestUrl === "/api/orders/lines/1/status" && options.method === "POST") {
        return mockJsonResponse({ ...sampleLine, status: "CUSTOMER_CANCELLED", statusLabel: "客户取消" });
      }
      if (requestUrl === "/api/orders/lines/2/status" && options.method === "POST") {
        return mockJsonResponse({ ...sampleLine2, status: "CUSTOMER_CANCELLED", statusLabel: "客户取消" });
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage();
    await flushPromises();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-select-2"]').setValue(true);
    await wrapper.get('[data-test="orders-cancel-button"]').trigger("click");
    await flushPromises();

    expect(showConfirm).toHaveBeenCalledWith("是否要取消此订单？");
    const statusCalls = fetch.mock.calls.filter(([requestUrl, requestOptions]) => (
      String(requestUrl).endsWith("/status") && requestOptions?.method === "POST"
    ));
    expect(statusCalls).toHaveLength(2);
    expect(JSON.parse(statusCalls[0][1].body)).toEqual({ status: "CUSTOMER_CANCELLED" });
    expect(wrapper.get('[data-test="orders-import-message"]').text()).toContain("已取消 2 条订单行");
  });

  it("关联有效开票信息时不允许批量取消", async () => {
    const invoicedLine = {
      ...sampleLine,
      invoiceDate: "2026-06-10",
      invoiceCompletionStatus: "已完成",
    };
    global.fetch = vi.fn((url) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponse([invoicedLine]));
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage();
    await flushPromises();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-cancel-button"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="app-alert-dialog"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="app-alert-message"]').text())
      .toBe("已关联开票信息，请先取消开票信息再取消订单。");
    expect(showConfirm).not.toHaveBeenCalled();
  });

  it("开票信息已客户取消时允许批量取消", async () => {
    const cancelledInvoiceLine = {
      ...sampleLine,
      invoiceDate: null,
      invoiceCompletionStatus: "未开票",
    };
    global.fetch = vi.fn((url, options = {}) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponse([cancelledInvoiceLine]));
      }
      if (requestUrl === "/api/orders/lines/1/status" && options.method === "POST") {
        return mockJsonResponse({ ...cancelledInvoiceLine, status: "CUSTOMER_CANCELLED", statusLabel: "客户取消" });
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage();
    await flushPromises();

    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-cancel-button"]').trigger("click");
    await flushPromises();

    expect(showConfirm).toHaveBeenCalledWith("是否要取消此订单？");
    expect(wrapper.get('[data-test="orders-import-message"]').text()).toContain("已取消 1 条订单行");
  });

  it("销售员不显示送货按钮", async () => {
    const wrapper = mountOrderLinesPage({ userRole: "SALES" });
    await flushPromises();

    expect(wrapper.find('[data-test="orders-deliver-button"]').exists()).toBe(false);
  });

  it("仓库用户可批量送货", async () => {
    const arrivedLine = { ...sampleLine, status: "ARRIVED", statusLabel: "已到货" };
    global.fetch = vi.fn((url, options = {}) => {
      const requestUrl = String(url);
      if (requestUrl === "/api/customers/selectable") {
        return mockJsonResponse(sampleCustomers);
      }
      if (requestUrl === "/api/suppliers/selectable") {
        return mockJsonResponse(sampleSuppliers);
      }
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/orders/lines?")) {
        return mockJsonResponse(pagedResponse([arrivedLine]));
      }
      if (requestUrl === "/api/orders/lines/1/status" && options.method === "POST") {
        return mockJsonResponse({ ...arrivedLine, status: "SHIPPED", statusLabel: "已发货" });
      }
      return mockJsonResponse({});
    });

    const wrapper = mountOrderLinesPage({ userRole: "WAREHOUSE" });
    await flushPromises();

    expect(wrapper.get('[data-test="orders-deliver-button"]').exists()).toBe(true);
    await wrapper.get('[data-test="orders-select-1"]').setValue(true);
    await wrapper.get('[data-test="orders-deliver-button"]').trigger("click");
    await flushPromises();

    expect(showConfirm).toHaveBeenCalledWith("是否确认送货？");
    const statusCall = fetch.mock.calls.find(([requestUrl, requestOptions]) => (
      requestUrl === "/api/orders/lines/1/status" && requestOptions?.method === "POST"
    ));
    expect(statusCall).toBeTruthy();
    expect(JSON.parse(statusCall[1].body)).toEqual({ status: "SHIPPED" });
    expect(wrapper.get('[data-test="orders-import-message"]').text()).toContain("已送货 1 条订单行");
  });
});
