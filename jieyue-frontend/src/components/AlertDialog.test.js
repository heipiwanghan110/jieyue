import { flushPromises, mount } from "@vue/test-utils";
import { describe, expect, it } from "vitest";
import AlertDialog from "./AlertDialog.vue";
import { alertAccept, showAlert, useAlertState } from "../lib/alert";

describe("AlertDialog", () => {
  it("shows message with a single confirm button", async () => {
    const wrapper = mount(AlertDialog);
    const prompt = showAlert("选择的数据采购组不同，不允许打印送货单");
    await flushPromises();

    expect(wrapper.get('[data-test="app-alert-title"]').text()).toBe("提示");
    expect(wrapper.get('[data-test="app-alert-message"]').text()).toBe("选择的数据采购组不同，不允许打印送货单");

    await wrapper.get('[data-test="app-alert-ok"]').trigger("click");
    await expect(prompt).resolves.toBeUndefined();
    expect(useAlertState().visible).toBe(false);
  });

  it("closes when alertAccept is called", async () => {
    mount(AlertDialog);
    showAlert("没有可打印的订单行数据");
    await flushPromises();

    alertAccept();
    expect(useAlertState().visible).toBe(false);
  });
});
