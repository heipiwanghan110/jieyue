import { flushPromises, mount } from "@vue/test-utils";
import { describe, expect, it } from "vitest";
import ConfirmDialog from "./ConfirmDialog.vue";
import { confirmAccept, confirmCancel, showConfirm, useConfirmState } from "../lib/confirm";

describe("ConfirmDialog", () => {
  it("只展示提示语句和操作按钮", async () => {
    const wrapper = mount(ConfirmDialog);
    const prompt = showConfirm("是否确认删除 3 条记录？");
    await flushPromises();

    expect(wrapper.get('[data-test="app-confirm-message"]').text()).toBe("是否确认删除 3 条记录？");
    expect(wrapper.text()).not.toContain("127.0.0.1");

    await wrapper.get('[data-test="app-confirm-ok"]').trigger("click");
    await expect(prompt).resolves.toBe(true);
    expect(useConfirmState().visible).toBe(false);
  });

  it("点击取消返回 false", async () => {
    const wrapper = mount(ConfirmDialog);
    const prompt = showConfirm("是否确认删除 1 条记录？");
    await flushPromises();

    confirmCancel();
    await expect(prompt).resolves.toBe(false);
  });
});
