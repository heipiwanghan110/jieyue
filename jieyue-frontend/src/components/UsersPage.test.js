import { flushPromises, mount } from "@vue/test-utils";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { showConfirm } from "../lib/confirm";
import UsersPage from "./UsersPage.vue";
import * as usersApi from "../api/users";

vi.mock("../lib/confirm", () => ({
  showConfirm: vi.fn(() => Promise.resolve(true)),
}));

const sampleSalesGroupInfos = {
  content: [
    {
      id: 1,
      companyShortName: "JY",
      groupLeader: "李四",
      groupMembers: ["王伟昭", "方君玉"],
      warehouseContact: "王五",
    },
    {
      id: 2,
      companyShortName: "LM",
      groupLeader: "刘海峰",
      groupMembers: [],
      warehouseContact: "",
    },
  ],
  page: 0,
  size: 200,
  totalElements: 2,
  totalPages: 1,
};

const sampleUsers = [
  {
    id: 2,
    username: "sales",
    displayName: "销售员",
    role: "SALES",
    roleLabel: "销售员",
    assigneeName: "王伟昭",
    salesGroup: null,
    passwordRevealable: true,
    enabled: true,
    enabledLabel: "启用",
  },
  {
    id: 3,
    username: "sales_lead",
    displayName: "销售组长",
    role: "SALES_LEAD",
    roleLabel: "销售组长",
    assigneeName: null,
    salesGroup: "JY",
    passwordRevealable: true,
    enabled: false,
    enabledLabel: "禁用",
  },
];

function mockJsonResponse(payload, ok = true) {
  return Promise.resolve({
    ok,
    status: ok ? 200 : 403,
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

function mockUsersPageApi(usersPayload = pagedResponse(sampleUsers)) {
  return vi.fn((url) => {
    const requestUrl = String(url);
    if (requestUrl.startsWith("/api/sales-group-infos")) {
      return mockJsonResponse(sampleSalesGroupInfos);
    }
    if (requestUrl.startsWith("/api/users")) {
      return mockJsonResponse(usersPayload);
    }
    return mockJsonResponse({});
  });
}

describe("用户管理页面", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", mockUsersPageApi());
    showConfirm.mockResolvedValue(true);
  });

  it("进入页面后展示用户列表", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    expect(wrapper.get('[data-test="user-table"]').text()).toContain("sales");
    expect(wrapper.get('[data-test="user-table"]').text()).toContain("***");
    expect(wrapper.get('[data-test="user-table"]').text()).toContain("JY");
  });

  it("可按销售组查询", async () => {
    let usersCallCount = 0;
    fetch.mockImplementation((url) => {
      const requestUrl = String(url);
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl.startsWith("/api/users")) {
        usersCallCount += 1;
        return mockJsonResponse(
          usersCallCount === 1
            ? pagedResponse(sampleUsers)
            : pagedResponse([sampleUsers[1]]),
        );
      }
      return mockJsonResponse({});
    });

    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-search-sales-group"]').setValue("JY");
    await wrapper.get(".filters").trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls.some(([requestUrl]) => (
      String(requestUrl).includes("salesGroup=JY")
    ))).toBe(true);
  });

  it("新增用户时隐藏下方用户列表", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    expect(wrapper.find('[data-test="user-table"]').exists()).toBe(true);

    await wrapper.get('[data-test="user-create-button"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-test="user-table"]').exists()).toBe(false);
    expect(wrapper.find(".filters").exists()).toBe(false);
    expect(wrapper.get('[data-test="user-form"]').exists()).toBe(true);
  });

  it("可新增用户", async () => {
    let usersCallCount = 0;
    fetch.mockImplementation((url, options = {}) => {
      const requestUrl = String(url);
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl === "/api/users" && options.method === "POST") {
        return mockJsonResponse({
          id: 10,
          username: "sales02",
          displayName: "销售员二号",
          role: "SALES",
          roleLabel: "销售员",
          assigneeName: "李销售",
          salesGroup: "LM",
        });
      }
      if (requestUrl.startsWith("/api/users")) {
        usersCallCount += 1;
        return mockJsonResponse(pagedResponse(sampleUsers));
      }
      return mockJsonResponse({});
    });

    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-create-button"]').trigger("click");
    expect(wrapper.find('[data-test="user-table"]').exists()).toBe(false);
    await wrapper.get('[data-test="user-form-username"]').setValue("sales02");
    await wrapper.get('[data-test="user-form-password"]').setValue("sales456");
    await wrapper.get('[data-test="user-form-sales-group"]').setValue("LM");
    await wrapper.get('[data-test="user-form-display-name"]').setValue("刘海峰");
    await wrapper.get('[data-test="user-form"]').trigger("submit.prevent");
    await flushPromises();

    const createCall = fetch.mock.calls.find(([requestUrl, options]) => (
      requestUrl === "/api/users" && options?.method === "POST"
    ));
    expect(createCall).toBeTruthy();
    expect(JSON.parse(createCall[1].body).salesGroup).toBe("LM");
  });

  it("编辑用户时隐藏下方用户列表", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    expect(wrapper.find('[data-test="user-table"]').exists()).toBe(true);

    await wrapper.get('[data-test="user-edit-3"]').trigger("click");
    await flushPromises();

    expect(wrapper.find('[data-test="user-table"]').exists()).toBe(false);
    expect(wrapper.find(".filters").exists()).toBe(false);
    expect(wrapper.get('[data-test="user-form"]').exists()).toBe(true);
  });

  it("可编辑用户", async () => {
    fetch.mockImplementation((url, options = {}) => {
      const requestUrl = String(url);
      if (requestUrl.startsWith("/api/sales-group-infos")) {
        return mockJsonResponse(sampleSalesGroupInfos);
      }
      if (requestUrl === "/api/users/3" && options.method === "PUT") {
        return mockJsonResponse({
          ...sampleUsers[1],
          salesGroup: "LM",
        });
      }
      return mockJsonResponse(pagedResponse(sampleUsers));
    });

    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-edit-3"]').trigger("click");
    await wrapper.get('[data-test="user-form-sales-group"]').setValue("LM");
    await wrapper.get('[data-test="user-form-display-name"]').setValue("刘海峰");
    await wrapper.get('[data-test="user-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(fetch.mock.calls.some((call) => call[0] === "/api/users/3" && call[1]?.method === "PUT")).toBe(true);
  });

  it("所属销售组选项来自销售组信息公司简称", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-create-button"]').trigger("click");
    await flushPromises();

    const options = wrapper.get('[data-test="user-form-sales-group"]').findAll("option");
    expect(options.map((option) => option.text())).toEqual(["请选择公司简称", "JY", "LM"]);
  });

  it("显示名称可直接输入编辑", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-create-button"]').trigger("click");
    await flushPromises();

    const displayNameField = wrapper.get('[data-test="user-form-display-name"]');
    expect(displayNameField.element.tagName).toBe("INPUT");

    await wrapper.get('[data-test="user-form-sales-group"]').setValue("JY");
    await displayNameField.setValue("自定义姓名");
    await flushPromises();

    expect(displayNameField.element.value).toBe("自定义姓名");
  });

  it("非管理员保存时所属销售组和显示名称必填", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-create-button"]').trigger("click");
    await wrapper.get('[data-test="user-form-username"]').setValue("sales03");
    await wrapper.get('[data-test="user-form-password"]').setValue("sales456");
    await wrapper.get('[data-test="user-form-role"]').setValue("SALES");
    await wrapper.get('[data-test="user-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(wrapper.get(".form-error").text()).toBe("所属销售组为必填项");
  });

  it("表单字段顺序为登录账号、密码、所属销售组、显示名称、角色", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-create-button"]').trigger("click");
    await flushPromises();

    const fieldOrder = wrapper
      .get('[data-test="user-form"]')
      .findAll('[data-test^="user-form-"]')
      .map((element) => element.attributes("data-test"));
    expect(fieldOrder.slice(0, 5)).toEqual([
      "user-form-username",
      "user-form-password",
      "user-form-sales-group",
      "user-form-display-name",
      "user-form-role",
    ]);
  });

  it("列表字段顺序为登录账号、密码、所属销售组、显示名称、角色、状态、操作", async () => {
    const wrapper = mount(UsersPage);
    await flushPromises();

    const headers = wrapper.get('[data-test="user-table"]').findAll("thead th").map((cell) => cell.text());
    expect(headers).toEqual(["登录账号", "密码", "所属销售组", "显示名称", "角色", "状态", "操作"]);
  });

  it("可启用或禁用用户", async () => {
    vi.spyOn(usersApi, "updateUserStatus").mockResolvedValue({ ...sampleUsers[0], enabled: false, enabledLabel: "禁用" });
    fetch.mockImplementation(mockUsersPageApi());

    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-toggle-status-2"]').trigger("click");
    await flushPromises();

    expect(showConfirm).toHaveBeenCalled();
    expect(usersApi.updateUserStatus).toHaveBeenCalledWith(2, false);
  });

  it("查看密码前需验证管理员密码", async () => {
    vi.spyOn(usersApi, "revealUserPassword").mockResolvedValue({ password: "sales123" });

    const wrapper = mount(UsersPage);
    await flushPromises();

    await wrapper.get('[data-test="user-password-toggle-2"]').trigger("click");
    expect(wrapper.get('[data-test="user-reveal-password-modal"]').exists()).toBe(true);

    await wrapper.get('[data-test="user-reveal-admin-password"]').setValue("admin123");
    await wrapper.get('[data-test="user-reveal-form"]').trigger("submit.prevent");
    await flushPromises();

    expect(usersApi.revealUserPassword).toHaveBeenCalledWith(2, "admin123");
    expect(wrapper.get('[data-test="user-password-2"]').text()).toBe("sales123");
  });
});
