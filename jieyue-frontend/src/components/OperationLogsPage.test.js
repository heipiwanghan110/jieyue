import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import OperationLogsPage from "./OperationLogsPage.vue";

function mockJsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 403,
    json: async () => payload,
  });
}

describe("操作日志页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
  });

  it("展示操作日志列表", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        modules: [{ value: "CUSTOMER", label: "客户基础资料" }],
        actions: [{ value: "CREATE", label: "新增" }],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
      content: [
        {
          id: 1,
          entityType: "CUSTOMER",
          entityTypeLabel: "客户基础资料",
          entityId: 10,
          fieldName: "CREATE",
          actionLabel: "新增",
          oldValue: null,
          newValue: "日志测试客户 (LOG-001)",
          operatorName: "管理员",
          createdAt: "2026-06-22T10:00:00",
        },
      ],
      page: 0,
      size: 10,
      totalPages: 1,
      totalElements: 1,
    }));

    const wrapper = mount(OperationLogsPage);
    await flushPromises();

    expect(wrapper.get('[data-test="operation-logs-table"]').text()).toContain("管理员");
    expect(wrapper.get('[data-test="operation-logs-table"]').text()).toContain("客户基础资料");
    expect(wrapper.get('[data-test="operation-logs-table"]').text()).toContain("日志测试客户");
  });

  it("可按条件查询", async () => {
    fetch
      .mockResolvedValueOnce(mockJsonResponse({
        modules: [],
        actions: [],
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        content: [],
        page: 0,
        size: 10,
        totalPages: 0,
        totalElements: 0,
      }))
      .mockResolvedValueOnce(mockJsonResponse({
        content: [],
        page: 0,
        size: 10,
        totalPages: 0,
        totalElements: 0,
      }));

    const wrapper = mount(OperationLogsPage);
    await flushPromises();

    await wrapper.get('[data-test="operation-logs-operator-filter"]').setValue("管理员");
    await wrapper.get('[data-test="operation-logs-filters"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls[2][0]).toContain("operatorName=%E7%AE%A1%E7%90%86%E5%91%98");
  });
});
