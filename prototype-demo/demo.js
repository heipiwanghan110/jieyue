const PAGE_TITLES = {
  dashboard: "首页",
  "order-groups": "订单组分析",
  "order-lines": "订单行台账",
  sku: "SKU资料",
  suppliers: "供应商资料",
  customers: "客户基础资料",
  "operation-logs": "操作日志",
  users: "用户管理",
};

const state = {
  loggedIn: false,
  page: "dashboard",
  orderLinesMode: "list",
  entryTab: "basic",
  modal: null,
};

function $(selector) {
  return document.querySelector(selector);
}

function $all(selector) {
  return [...document.querySelectorAll(selector)];
}

function showToast(message) {
  const toast = $("#toast");
  toast.textContent = message;
  toast.classList.add("show");
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => toast.classList.remove("show"), 2400);
}

function setLoggedIn(value) {
  state.loggedIn = value;
  $("#login-screen").classList.toggle("hidden", value);
  $("#app-shell").classList.toggle("hidden", !value);
}

function setPage(page) {
  state.page = page;
  state.orderLinesMode = "list";

  $all(".nav-item").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.page === page);
  });

  $("#page-title").textContent = PAGE_TITLES[page] || page;

  $all("[data-view]").forEach((el) => {
    el.classList.toggle("hidden", el.dataset.view !== page);
  });

  updateOrderLinesView();
}

function updateOrderLinesView() {
  const isOrderLines = state.page === "order-lines";
  const isEntry = isOrderLines && state.orderLinesMode === "entry";

  $("#order-lines-list").classList.toggle("hidden", !isOrderLines || isEntry);
  $("#order-lines-entry").classList.toggle("hidden", !isEntry);

  if (isEntry) {
    $("#page-title").textContent = "订单行台账";
  }
}

function setEntryTab(tab) {
  state.entryTab = tab;
  $all(".entry-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.tab === tab);
  });
  $all("[data-entry-panel]").forEach((panel) => {
    panel.classList.toggle("hidden", panel.dataset.entryPanel !== tab);
  });
}

function openEntryForm() {
  state.orderLinesMode = "entry";
  state.entryTab = "basic";
  setEntryTab("basic");
  updateOrderLinesView();
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function closeEntryForm() {
  state.orderLinesMode = "list";
  updateOrderLinesView();
}

function openModal(name) {
  state.modal = name;
  $(`#modal-${name}`).classList.remove("hidden");
}

function closeModal() {
  if (state.modal) {
    $(`#modal-${state.modal}`).classList.add("hidden");
  }
  state.modal = null;
}

function bindEvents() {
  $("#login-form").addEventListener("submit", (event) => {
    event.preventDefault();
    setLoggedIn(true);
    setPage("dashboard");
    showToast("登录成功（演示数据）");
  });

  $("#logout-button").addEventListener("click", () => {
    setLoggedIn(false);
    closeModal();
    showToast("已退出登录");
  });

  $all(".nav-item").forEach((btn) => {
    btn.addEventListener("click", () => setPage(btn.dataset.page));
  });

  $all(".entry-tab").forEach((btn) => {
    btn.addEventListener("click", () => setEntryTab(btn.dataset.tab));
  });

  $("#orders-entry-button").addEventListener("click", openEntryForm);
  $("#order-entry-close").addEventListener("click", closeEntryForm);
  $("#order-entry-cancel").addEventListener("click", closeEntryForm);

  $("#order-entry-form").addEventListener("submit", (event) => {
    event.preventDefault();
    closeEntryForm();
    showToast("订单行录入成功（演示）");
  });

  $("#order-entry-match-sku").addEventListener("click", () => {
    showToast("已匹配 SKU：DOUBLE TAPE（演示）");
  });

  $all("[data-open-modal]").forEach((btn) => {
    btn.addEventListener("click", () => openModal(btn.dataset.openModal));
  });

  $all("[data-close-modal]").forEach((btn) => {
    btn.addEventListener("click", closeModal);
  });

  $all(".modal-backdrop").forEach((backdrop) => {
    backdrop.addEventListener("click", (event) => {
      if (event.target === backdrop) {
        closeModal();
      }
    });
  });

  $all("[data-demo-action]").forEach((btn) => {
    btn.addEventListener("click", () => showToast(btn.dataset.demoAction));
  });

  $("#commission-edit-form").addEventListener("submit", (event) => {
    event.preventDefault();
    closeModal();
    showToast("提成比例已更新（演示）");
  });
}

document.addEventListener("DOMContentLoaded", () => {
  bindEvents();
  setEntryTab("basic");
});
