const titles = {
  dashboard: "首页",
  orders: "订单管理",
  sku: "SKU资料",
  suppliers: "供应商资料",
  customers: "客户基础资料",
  commission: "提成结算",
};

const navItems = document.querySelectorAll(".nav-item");
const pages = document.querySelectorAll(".page");
const pageTitle = document.querySelector("#pageTitle");

navItems.forEach((item) => {
  item.addEventListener("click", () => {
    const target = item.dataset.page;

    navItems.forEach((nav) => nav.classList.toggle("active", nav === item));
    pages.forEach((page) => page.classList.toggle("active", page.id === target));
    pageTitle.textContent = titles[target] || "首页";
  });
});
