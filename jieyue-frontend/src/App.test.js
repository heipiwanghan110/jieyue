import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App.vue";
import { clearStoredToken } from "./api/auth";

const adminMenus = [
  { key: "dashboard", label: "首页" },
  {
    key: "orders",
    label: "订单信息",
    children: [
      { key: "order-lines", label: "订单行台账" },
      { key: "no-order-deliveries", label: "无订单送货记录" },
      { key: "invoice-infos", label: "开票信息" },
    ],
  },
  {
    key: "master-data",
    label: "基础资料",
    children: [
      { key: "sku", label: "SKU资料" },
      { key: "suppliers", label: "供应商资料" },
      { key: "customers", label: "客户基础资料" },
      { key: "sales-group-infos", label: "销售组信息" },
    ],
  },
  { key: "operation-logs", label: "操作日志" },
  { key: "users", label: "用户管理" },
];

const salesMenus = [
  { key: "dashboard", label: "首页" },
  {
    key: "orders",
    label: "订单信息",
    children: [
      { key: "order-lines", label: "订单行台账" },
      { key: "no-order-deliveries", label: "无订单送货记录" },
      { key: "invoice-infos", label: "开票信息" },
    ],
  },
  {
    key: "master-data",
    label: "基础资料",
    children: [
      { key: "sku", label: "SKU资料" },
      { key: "customers", label: "客户基础资料" },
      { key: "sales-group-infos", label: "销售组信息" },
    ],
  },
];

function collectMenuLabels(menus) {
  return menus.flatMap((menu) => [menu.label, ...(menu.children ?? []).map((child) => child.label)]);
}

function mockJsonResponse(payload, ok = true, status = ok ? 200 : 401) {
  return Promise.resolve({
    ok,
    status,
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

describe("捷粤订单与提成管理系统", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    clearStoredToken();
  });

  it("未登录时显示新版登录表单", async () => {
    const wrapper = mount(App);
    await flushPromises();

    expect(wrapper.find('[data-test="login-form"]').exists()).toBe(true);
    expect(wrapper.text()).toContain("AW");
    expect(wrapper.get('[data-test="login-username"]').attributes("placeholder")).toBe("例如 admin…");
    expect(wrapper.text()).toContain("测试账号");
  });

  it("空表单提交显示字段校验错误", async () => {
    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="login-form"]').trigger("submit.prevent");
    await flushPromises();
    await new Promise((resolve) => setTimeout(resolve, 450));

    expect(wrapper.text()).toContain("请输入用户名");
    expect(wrapper.text()).toContain("请输入密码");
  });

  it("管理员登录后展示当前用户和全部一级菜单", async () => {
    fetch.mockImplementation((url) => {
      if (url === "/api/auth/login") {
        return mockJsonResponse({
          token: "admin-token",
          username: "admin",
          displayName: "管理员",
          role: "ADMIN",
          roleLabel: "管理员",
          menus: adminMenus,
        });
      }
      if (String(url).startsWith("/api/dashboard/summary")) {
        return mockJsonResponse({
          metrics: {
            orderedCount: 36,
            arrivedCount: 12,
            shippedCount: 8,
            monthlyCommission: 18420,
          },
          recentOrderLines: [],
        });
      }
      if (String(url).includes("/api/commission/report")) {
        return mockJsonResponse({
          orderMonth: "2026-06",
          totalInvoicedAmount: 0,
          totalCommission: 0,
          details: [],
        });
      }
      return mockJsonResponse({});
    });

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="login-username"]').setValue("admin");
    await wrapper.get('[data-test="login-password"]').setValue("admin123");
    await wrapper.get('[data-test="login-form"]').trigger("submit.prevent");
    await flushPromises();
    await new Promise((resolve) => setTimeout(resolve, 900));
    await flushPromises();

    expect(wrapper.get('[data-test="user-display-name"]').text()).toBe("管理员");
    expect(wrapper.get('[data-test="user-role"]').text()).toBe("管理员");
    collectMenuLabels(adminMenus).forEach((label) => {
      expect(wrapper.text()).toContain(label);
    });
    expect(wrapper.text()).not.toContain("订单组分析");
  });

  it("销售员登录后只展示授权菜单", async () => {
    fetch.mockImplementation((url) => {
      if (url === "/api/auth/login") {
        return mockJsonResponse({
          token: "sales-token",
          username: "sales",
          displayName: "销售员张三",
          role: "SALES",
          roleLabel: "销售员",
          menus: salesMenus,
        });
      }
      if (String(url).startsWith("/api/dashboard/summary")) {
        return mockJsonResponse({
          metrics: {
            orderedCount: 10,
            arrivedCount: 4,
            shippedCount: 2,
            monthlyCommission: 5000,
          },
          recentOrderLines: [],
        });
      }
      if (String(url).includes("/api/commission/report")) {
        return mockJsonResponse({
          orderMonth: "2026-06",
          totalInvoicedAmount: 0,
          totalCommission: 0,
          details: [],
        });
      }
      return mockJsonResponse({});
    });

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="login-username"]').setValue("sales");
    await wrapper.get('[data-test="login-password"]').setValue("sales123");
    await wrapper.get('[data-test="login-form"]').trigger("submit.prevent");
    await flushPromises();
    await new Promise((resolve) => setTimeout(resolve, 900));
    await flushPromises();

    expect(wrapper.get('[data-test="user-display-name"]').text()).toBe("销售员张三");
    expect(wrapper.text()).not.toContain("供应商资料");
    expect(wrapper.text()).not.toContain("提成结算");
  });

  it("已登录管理员可切换订单行台账页面", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 36,
          arrivedCount: 12,
          shippedCount: 8,
          monthlyCommission: 18420,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse([]))
      .mockResolvedValueOnce(mockJsonResponse([]))
      .mockResolvedValueOnce(mockJsonResponse({
        content: [],
        page: 0,
        size: 10,
        totalElements: 0,
        totalPages: 0,
      }));

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="nav-order-lines"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="page-title"]').text()).toBe("订单行台账");
    expect(wrapper.get('[data-test="order-lines-page"]').exists()).toBe(true);
  });

  it("管理员可进入SKU资料页面", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 36,
          arrivedCount: 12,
          shippedCount: 8,
          monthlyCommission: 18420,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()));

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="nav-sku"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="page-title"]').text()).toBe("SKU资料");
    expect(wrapper.get('[data-test="sku-page"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="sku-create-button"]').text()).toBe("新增SKU");
  });

  it("管理员可进入供应商资料页面", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 36,
          arrivedCount: 12,
          shippedCount: 8,
          monthlyCommission: 18420,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()));

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="nav-suppliers"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="page-title"]').text()).toBe("供应商资料");
    expect(wrapper.get('[data-test="suppliers-page"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="supplier-create-button"]').text()).toBe("新增供应商");
  });

  it("管理员可进入客户基础资料页面", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 36,
          arrivedCount: 12,
          shippedCount: 8,
          monthlyCommission: 18420,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()));

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="nav-customers"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="page-title"]').text()).toBe("客户基础资料");
    expect(wrapper.get('[data-test="customers-page"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="customer-create-button"]').text()).toBe("新增客户");
  });

  it("首页展示销售组统计与提成结算", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        salesGroupStatistics: [
          { salesGroup: "JY", monthlyOrderAmount: 12000 },
        ],
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        orderMonth: "2026-06",
        totalInvoicedAmount: 0,
        totalCommission: 0,
        details: [],
      }));

    const wrapper = mount(App);
    await flushPromises();

    expect(wrapper.text()).toContain("销售组维度统计查询");
    expect(wrapper.text()).toContain("提成结算");
    expect(wrapper.get('[data-test="dashboard-sales-group-statistics"]').exists()).toBe(true);
    expect(wrapper.find('[data-test="dashboard-recent-table"]').exists()).toBe(false);
    expect(wrapper.get('[data-test="commission-page"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="dashboard-month-from"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="dashboard-month-to"]').exists()).toBe(true);
    expect(wrapper.get('[data-test="dashboard-query-button"]').exists()).toBe(true);
    expect(wrapper.find('[data-test="commission-order-month"]').exists()).toBe(false);
    expect(wrapper.get('[data-test="workspace-tab-dashboard"]').exists()).toBe(true);
  });

  it("切换统计月份后点击查询会重新加载首页数据", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    const queriedSummary = {
      selectedMonth: "2026-05",
      selectedMonthFrom: "2026-05",
      selectedMonthTo: "2026-05",
      metrics: {
        orderedCount: 28,
        arrivedCount: 12,
        shippedCount: 9,
        monthlyCommission: 12000,
      },
      recentOrderLines: [],
    };
    const queriedReport = {
      orderMonth: "2026-05",
      orderMonthFrom: "2026-05",
      orderMonthTo: "2026-05",
      totalInvoicedAmount: 0,
      totalCommission: 0,
      details: [],
    };

    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        selectedMonth: "2026-06",
        selectedMonthFrom: "2026-06",
        selectedMonthTo: "2026-06",
        metrics: {
          orderedCount: 28,
          arrivedCount: 12,
          shippedCount: 9,
          monthlyCommission: 18600,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        orderMonth: "2026-06",
        orderMonthFrom: "2026-06",
        orderMonthTo: "2026-06",
        totalInvoicedAmount: 0,
        totalCommission: 0,
        details: [],
      }))
      .mockImplementation((url) => {
        const target = String(url);
        if (target.includes("/api/dashboard/summary")) {
          return mockJsonResponse(queriedSummary);
        }
        if (target.includes("/api/commission/report")) {
          return mockJsonResponse(queriedReport);
        }
        return mockJsonResponse({});
      });

    const wrapper = mount(App);
    await flushPromises();

    const callsBeforeQuery = fetch.mock.calls.length;
    const monthFromInput = wrapper.get('[data-test="dashboard-month-from"]');
    const monthToInput = wrapper.get('[data-test="dashboard-month-to"]');
    monthFromInput.element.value = "2026-05";
    await monthFromInput.trigger("input");
    monthToInput.element.value = "2026-05";
    await monthToInput.trigger("input");
    await flushPromises();
    expect(fetch.mock.calls.length).toBe(callsBeforeQuery);

    await wrapper.get('[data-test="dashboard-month-bar"]').trigger("submit");
    await flushPromises();

    const requestedUrls = fetch.mock.calls.slice(callsBeforeQuery).map((call) => String(call[0]));
    expect(requestedUrls.some((url) => url.includes("/api/dashboard/summary") && url.includes("2026-05"))).toBe(true);
    expect(requestedUrls.some((url) => url.includes("/api/commission/report") && url.includes("2026-05"))).toBe(true);
  });

  it("首页不显示提成结算菜单项", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 28,
          arrivedCount: 12,
          shippedCount: 9,
          monthlyCommission: 18600,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        orderMonth: "2026-06",
        totalInvoicedAmount: 0,
        totalCommission: 0,
        details: [],
      }));

    const wrapper = mount(App);
    await flushPromises();

    expect(wrapper.find('[data-test="nav-commission"]').exists()).toBe(false);
    expect(wrapper.get('[data-test="commission-page"]').exists()).toBe(true);
  });

  it("首页不显示顶部导入Excel按钮", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 28,
          arrivedCount: 12,
          shippedCount: 9,
          monthlyCommission: 18600,
        },
        recentOrderLines: [],
      }));

    const wrapper = mount(App);
    await flushPromises();

    expect(wrapper.find('[data-test="topbar-import-button"]').exists()).toBe(false);
  });

  it("订单行台账页使用页面内导入按钮", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 28,
          arrivedCount: 12,
          shippedCount: 9,
          monthlyCommission: 18600,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({ content: [], page: 0, size: 10, totalPages: 0, totalElements: 0 }));

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="nav-order-lines"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-test="topbar-import-button"]').exists()).toBe(false);
    expect(wrapper.get('[data-test="orders-import-button"]').exists()).toBe(true);
  });

  it("点击菜单会生成页签且同页面不重复", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 28,
          arrivedCount: 12,
          shippedCount: 9,
          monthlyCommission: 18600,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        orderMonth: "2026-06",
        totalInvoicedAmount: 0,
        totalCommission: 0,
        details: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({ content: [], page: 0, size: 10, totalPages: 0, totalElements: 0 }))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()));

    const wrapper = mount(App);
    await flushPromises();

    expect(wrapper.findAll('[data-test="workspace-tab-dashboard"]')).toHaveLength(1);

    await wrapper.get('[data-test="nav-order-lines"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="nav-sku"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="nav-order-lines"]').trigger("click");
    await flushPromises();

    expect(wrapper.findAll(".workspace-tab")).toHaveLength(3);
    expect(wrapper.findAll('[data-test="workspace-tab-order-lines"]')).toHaveLength(1);
    expect(wrapper.get('[data-test="workspace-tab-order-lines"]').classes()).toContain("active");
  });

  it("切换页签保留页面实例且可单独关闭", async () => {
    sessionStorage.setItem("jieyue_auth_token", "admin-token");
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        username: "admin",
        displayName: "管理员",
        role: "ADMIN",
        roleLabel: "管理员",
        menus: adminMenus,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        metrics: {
          orderedCount: 28,
          arrivedCount: 12,
          shippedCount: 9,
          monthlyCommission: 18600,
        },
        recentOrderLines: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        orderMonth: "2026-06",
        totalInvoicedAmount: 0,
        totalCommission: 0,
        details: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({ content: [], page: 0, size: 10, totalPages: 0, totalElements: 0 }))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()))
      .mockResolvedValueOnce(mockJsonResponse(emptyPagedResponse()));

    const wrapper = mount(App);
    await flushPromises();

    await wrapper.get('[data-test="nav-order-lines"]').trigger("click");
    await flushPromises();
    await wrapper.get('[data-test="nav-sku"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="workspace-tab-sku"]').classes()).toContain("active");
    expect(wrapper.get('[data-test="page-title"]').text()).toBe("SKU资料");
    expect(wrapper.find('[data-test="order-lines-page"]').exists()).toBe(true);
    expect(wrapper.find('[data-test="sku-page"]').exists()).toBe(true);

    await wrapper.get('[data-test="workspace-tab-order-lines"]').trigger("click");
    await flushPromises();

    expect(wrapper.get('[data-test="workspace-tab-order-lines"]').classes()).toContain("active");
    expect(wrapper.get('[data-test="page-title"]').text()).toBe("订单行台账");
    expect(wrapper.find('[data-test="order-lines-page"]').exists()).toBe(true);
    expect(wrapper.find('[data-test="sku-page"]').exists()).toBe(true);

    await wrapper.get('[data-test="workspace-tab-close-sku"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-test="workspace-tab-sku"]').exists()).toBe(false);
    expect(wrapper.find('[data-test="sku-page"]').exists()).toBe(false);
    expect(wrapper.get('[data-test="workspace-tab-order-lines"]').classes()).toContain("active");
  });
});
