<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { fetchCurrentUser, logout } from "./api/auth";
import { exportSalesGroupDashboardStatistics, fetchDashboardSummary, updateSalesGroupDashboardExpenses } from "./api/dashboard";
import CommissionPage from "./components/CommissionPage.vue";
import ConfirmDialog from "./components/ConfirmDialog.vue";
import AlertDialog from "./components/AlertDialog.vue";
import CustomersPage from "./components/CustomersPage.vue";
import InvoiceInfosPage from "./components/InvoiceInfosPage.vue";
import LoginPage from "./components/LoginPage.vue";
import NoOrderDeliveriesPage from "./components/NoOrderDeliveriesPage.vue";
import OperationLogsPage from "./components/OperationLogsPage.vue";
import OrderLinesPage from "./components/OrderLinesPage.vue";
import SalesGroupPeoplePage from "./components/SalesGroupPeoplePage.vue";
import SalesGroupInfosPage from "./components/SalesGroupInfosPage.vue";
import SkuPage from "./components/SkuPage.vue";
import SuppliersPage from "./components/SuppliersPage.vue";
import UsersPage from "./components/UsersPage.vue";
import WorkspaceTabs from "./components/WorkspaceTabs.vue";

const currentUser = ref(null);
const authReady = ref(false);
const activePage = ref("dashboard");
const openTabs = ref([]);
const orderLineFocusTarget = ref(null);
const dashboardData = ref(null);
const dashboardLoading = ref(false);
const dashboardMonthFrom = ref(new Date().toISOString().slice(0, 7));
const dashboardMonthTo = ref(new Date().toISOString().slice(0, 7));
const dashboardAppliedMonthFrom = ref(new Date().toISOString().slice(0, 7));
const dashboardAppliedMonthTo = ref(new Date().toISOString().slice(0, 7));
const dashboardExpenseSaving = ref({});
const dashboardExpenseError = ref("");
const dashboardExporting = ref(false);
const dashboardTooltip = ref(null);

const dashboardExpenseFields = [
  {
    key: "salaryExpense",
    label: "工资薪金",
    description: "手动录入字段，只允许数字，最多保留两位小数；参与净利润计算。",
    editable: true,
  },
  {
    key: "entertainmentExpense",
    label: "招待",
    description: "手动录入字段，只允许数字，最多保留两位小数；参与净利润计算。",
    editable: true,
  },
  {
    key: "businessExpense",
    label: "商务",
    description: "手动录入字段，只允许数字，最多保留两位小数；参与净利润计算。",
    editable: true,
  },
  {
    key: "rentExpense",
    label: "房租",
    description: "手动录入字段，只允许数字，最多保留两位小数；参与净利润计算。",
    editable: true,
  },
  {
    key: "otherExpense",
    label: "其他(财务/等)",
    description: "手动录入字段，只允许数字，最多保留两位小数；参与净利润计算。",
    editable: true,
  },
  {
    key: "taxExpense",
    label: "税金",
    description: "手动录入字段，只允许数字，最多保留两位小数；参与净利润计算。",
    editable: true,
  },
];

const dashboardStatisticColumns = [
  { key: "salesGroup", label: "销售组", description: "销售组名称，来源于销售组信息和订单行台账中的销售组。" },
  { key: "annualRevenue", label: "年营业额", description: "取开票信息中的销售未税总额；按开票日属于当前年度汇总；只统计订单号能关联订单行台账 PO1+PO2 且订单现况非客户取消的开票信息；按关联订单行销售组归集。" },
  { key: "monthlyRevenue", label: "当月营业额", description: "取开票信息中的销售未税总额；按开票日属于当前自然月汇总；只统计订单号能关联订单行台账 PO1+PO2 且订单现况非客户取消的开票信息；按关联订单行销售组归集。" },
  { key: "annualOrderAmount", label: "年订单金额", description: "当前年度内，按订单行台账下单日期筛选，汇总该销售组订单现况非客户取消的销售未税总价。" },
  { key: "monthlyOrderAmount", label: "当月订单金额", description: "当前自然月内，按订单行台账下单日期筛选，汇总该销售组订单现况非客户取消的销售未税总价。" },
  { key: "totalOrderQuantity", label: "累计订单(件)", description: "该销售组订单现况不为客户取消的订单数量合计。" },
  { key: "monthlyOrderQuantity", label: "当月订单件(件)", description: "当前自然月内，订单现况不为空且现况不是客户取消的订单数量合计。" },
  { key: "pendingOrderCount", label: "待处理订单(件)", description: "该销售组中订单现况为空的订单行数量。" },
  { key: "monthlyInvoicedPurchaseCost", label: "已开票对象的采购成本", description: "当前自然月内，按订单行台账下单日期筛选已开票订单，汇总该销售组成本未税总价。" },
  { key: "difference", label: "差额", description: "差额 = 当月订单金额 - 已开票对象的采购成本。" },
  ...dashboardExpenseFields,
  { key: "netProfit", label: "净利润", description: "净利润 = 差额 -（工资薪金 + 招待 + 商务 + 房租 + 其他 + 税金）。" },
];

function resolvePageLabel(pageKey) {
  const menus = currentUser.value?.menus ?? [];
  for (const item of menus) {
    if (item.key === pageKey) {
      return item.label;
    }
    for (const child of item.children ?? []) {
      if (child.key === pageKey) {
        return child.label;
      }
    }
  }
  return "首页";
}

const pageTitle = computed(() => {
  const activeTab = openTabs.value.find((tab) => tab.key === activePage.value);
  if (activeTab) {
    return activeTab.label;
  }
  return resolvePageLabel(activePage.value);
});

const dashboardExpenseEditable = computed(
  () => dashboardAppliedMonthFrom.value === dashboardAppliedMonthTo.value,
);

function dashboardMonthRange() {
  return {
    monthFrom: dashboardAppliedMonthFrom.value,
    monthTo: dashboardAppliedMonthTo.value,
  };
}

function normalizeDashboardMonthRange() {
  if (dashboardMonthFrom.value > dashboardMonthTo.value) {
    const swappedFrom = dashboardMonthTo.value;
    dashboardMonthTo.value = dashboardMonthFrom.value;
    dashboardMonthFrom.value = swappedFrom;
  }
}

function syncAppliedDashboardMonths() {
  normalizeDashboardMonthRange();
  dashboardAppliedMonthFrom.value = dashboardMonthFrom.value;
  dashboardAppliedMonthTo.value = dashboardMonthTo.value;
}

async function handleDashboardQuery() {
  syncAppliedDashboardMonths();
  await loadDashboard();
}

function isNavGroupActive(item) {
  return (item.children ?? []).some((child) => child.key === activePage.value);
}

const expandedNavGroups = ref({});

function initExpandedNavGroups(menus) {
  const next = { ...expandedNavGroups.value };
  for (const item of menus ?? []) {
    if (item.children?.length && next[item.key] === undefined) {
      next[item.key] = true;
    }
  }
  expandedNavGroups.value = next;
}

function isNavGroupExpanded(groupKey) {
  return expandedNavGroups.value[groupKey] !== false;
}

function toggleNavGroup(groupKey) {
  expandedNavGroups.value = {
    ...expandedNavGroups.value,
    [groupKey]: !isNavGroupExpanded(groupKey),
  };
}

function expandNavGroupForPage(pageKey) {
  for (const item of currentUser.value?.menus ?? []) {
    if ((item.children ?? []).some((child) => child.key === pageKey)) {
      expandedNavGroups.value = { ...expandedNavGroups.value, [item.key]: true };
      return;
    }
  }
}

const showCommissionPanel = computed(() => {
  const role = currentUser.value?.role;
  return role === "ADMIN" || role === "SALES_LEAD";
});

function formatCommission(value) {
  if (value == null) {
    return "—";
  }
  return `¥${Number(value).toLocaleString("zh-CN", { minimumFractionDigits: 0, maximumFractionDigits: 0 })}`;
}

function formatDashboardNumber(value) {
  if (value == null || value === "") {
    return "";
  }
  const number = Number(value);
  if (!Number.isFinite(number)) {
    return "";
  }
  return number.toLocaleString("zh-CN", { maximumFractionDigits: 2 });
}

function showDashboardTooltip(description, event) {
  if (!description) {
    return;
  }
  dashboardTooltip.value = {
    text: description,
    x: event.clientX + 12,
    y: event.clientY + 12,
  };
}

function moveDashboardTooltip(event) {
  if (!dashboardTooltip.value) {
    return;
  }
  dashboardTooltip.value = {
    ...dashboardTooltip.value,
    x: event.clientX + 12,
    y: event.clientY + 12,
  };
}

function focusDashboardTooltip(description, event) {
  const rect = event.currentTarget.getBoundingClientRect();
  dashboardTooltip.value = {
    text: description,
    x: rect.left + rect.width + 8,
    y: rect.top + rect.height + 8,
  };
}

function hideDashboardTooltip() {
  dashboardTooltip.value = null;
}

function normalizeDashboardExpense(value) {
  if (value == null || value === "") {
    return null;
  }
  const number = Number(value);
  return Number.isFinite(number) ? number : null;
}

function sanitizeDashboardExpense(value) {
  const raw = String(value ?? "").replace(/[^\d.]/g, "");
  const parts = raw.split(".");
  const integerPart = parts[0] ?? "";
  const decimalPart = parts.slice(1).join("").slice(0, 2);
  if (!parts.length || parts.length === 1) {
    return integerPart;
  }
  return `${integerPart}.${decimalPart}`;
}

function updateDashboardExpense(row, key, value) {
  row[key] = sanitizeDashboardExpense(value);
}

function dashboardExpensePayload(row) {
  return dashboardExpenseFields
    .filter((field) => field.editable)
    .reduce((payload, field) => {
      payload[field.key] = normalizeDashboardExpense(row[field.key]);
      return payload;
    }, {});
}

async function saveDashboardExpense(row) {
  if (!row?.salesGroup || dashboardExpenseSaving.value[row.salesGroup]) {
    return;
  }
  dashboardExpenseError.value = "";
  dashboardExpenseSaving.value = { ...dashboardExpenseSaving.value, [row.salesGroup]: true };
  try {
    const updated = await updateSalesGroupDashboardExpenses(
      row.salesGroup,
      dashboardExpensePayload(row),
      dashboardMonthRange(),
    );
    const rows = dashboardData.value?.salesGroupStatistics ?? [];
    const index = rows.findIndex((item) => item.salesGroup === updated.salesGroup);
    if (index >= 0) {
      rows.splice(index, 1, updated);
    }
  } catch (error) {
    dashboardExpenseError.value = error?.message || "保存销售组费用失败";
  } finally {
    const { [row.salesGroup]: _ignored, ...rest } = dashboardExpenseSaving.value;
    dashboardExpenseSaving.value = rest;
  }
}

async function handleDashboardExport() {
  if (dashboardExporting.value) {
    return;
  }
  dashboardExpenseError.value = "";
  dashboardExporting.value = true;
  try {
    await exportSalesGroupDashboardStatistics(dashboardMonthRange());
  } catch (error) {
    dashboardExpenseError.value = error?.message || "导出销售组统计失败";
  } finally {
    dashboardExporting.value = false;
  }
}

async function loadDashboard() {
  dashboardLoading.value = true;
  try {
    dashboardData.value = await fetchDashboardSummary(dashboardMonthRange());
  } catch {
    dashboardData.value = null;
  } finally {
    dashboardLoading.value = false;
  }
}

function resetWorkspace(pageKey) {
  const key = pageKey || "dashboard";
  openTabs.value = [{ key, label: resolvePageLabel(key) }];
  activePage.value = key;
}

function openPage(pageKey) {
  if (pageKey === "order-lines") {
    orderLineFocusTarget.value = null;
  }
  const isNewTab = !openTabs.value.some((tab) => tab.key === pageKey);
  if (isNewTab) {
    openTabs.value.push({ key: pageKey, label: resolvePageLabel(pageKey) });
    if (pageKey === "dashboard" && currentUser.value) {
      handleDashboardQuery();
    }
  }
  activePage.value = pageKey;
}

function selectTab(pageKey) {
  activePage.value = pageKey;
}

function closeTab(pageKey) {
  if (openTabs.value.length <= 1) {
    return;
  }
  const index = openTabs.value.findIndex((tab) => tab.key === pageKey);
  if (index < 0) {
    return;
  }
  openTabs.value.splice(index, 1);
  if (activePage.value === pageKey) {
    const nextTab = openTabs.value[Math.min(index, openTabs.value.length - 1)];
    activePage.value = nextTab.key;
  }
}

async function restoreSession() {
  try {
    currentUser.value = await fetchCurrentUser();
    initExpandedNavGroups(currentUser.value?.menus);
    const initialPage = currentUser.value?.menus?.[0]?.key ?? "dashboard";
    resetWorkspace(initialPage);
    expandNavGroupForPage(activePage.value);
    if (activePage.value === "dashboard") {
      await handleDashboardQuery();
    }
  } catch {
    currentUser.value = null;
    openTabs.value = [];
  } finally {
    authReady.value = true;
  }
}

function handleLoginSuccess(user) {
  currentUser.value = user;
  initExpandedNavGroups(user.menus);
  const initialPage = user.menus?.[0]?.key ?? "dashboard";
  resetWorkspace(initialPage);
  expandNavGroupForPage(activePage.value);
  if (activePage.value === "dashboard") {
    handleDashboardQuery();
  }
}

async function handleLogout() {
  await logout();
  currentUser.value = null;
  openTabs.value = [];
  activePage.value = "dashboard";
  dashboardData.value = null;
}

function handleInvoiceOrderJump(target) {
  orderLineFocusTarget.value = {
    ...target,
    token: Date.now(),
  };
  if (!openTabs.value.some((tab) => tab.key === "order-lines")) {
    openTabs.value.push({ key: "order-lines", label: resolvePageLabel("order-lines") });
  }
  activePage.value = "order-lines";
}

watch(activePage, (page) => {
  expandNavGroupForPage(page);
});

onMounted(restoreSession);
</script>

<template>
  <section v-if="!authReady" class="auth-loading" aria-live="polite">
    <div class="auth-loading-card">
      <p>正在加载…</p>
      <small>若长时间停留在此，请确认后端已启动（端口 8080），或刷新页面重试。</small>
    </div>
  </section>

  <LoginPage v-else-if="!currentUser" @success="handleLoginSuccess" />

  <main v-else class="app-shell">
    <aside class="sidebar" aria-label="主菜单">
      <div class="brand">
        <span class="brand-mark">AW</span>
        <div>
          <strong>AW</strong>
          <small>订单与提成系统</small>
        </div>
      </div>

      <nav class="nav-list">
        <template v-for="item in currentUser.menus" :key="item.key">
          <button
            v-if="!item.children?.length"
            class="nav-item"
            :class="{ active: activePage === item.key }"
            :data-test="`nav-${item.key}`"
            type="button"
            @click="openPage(item.key)"
          >
            {{ item.label }}
          </button>
          <div
            v-else
            class="nav-group"
            :class="{
              'nav-group-active': isNavGroupActive(item),
              'nav-group-expanded': isNavGroupExpanded(item.key),
            }"
          >
            <button
              class="nav-group-toggle"
              type="button"
              :aria-expanded="isNavGroupExpanded(item.key)"
              :data-test="`nav-group-${item.key}`"
              @click="toggleNavGroup(item.key)"
            >
              <span>{{ item.label }}</span>
              <span class="nav-group-chevron" aria-hidden="true">{{ isNavGroupExpanded(item.key) ? "▾" : "▸" }}</span>
            </button>
            <div v-show="isNavGroupExpanded(item.key)" class="nav-group-children">
              <button
                v-for="child in item.children"
                :key="child.key"
                class="nav-item nav-sub-item"
                :class="{ active: activePage === child.key }"
                :data-test="`nav-${child.key}`"
                type="button"
                @click="openPage(child.key)"
              >
                {{ child.label }}
              </button>
            </div>
          </div>
        </template>
      </nav>
    </aside>

    <section class="content-panel">
      <header class="topbar">
        <div>
          <p class="eyebrow">核心工作台</p>
          <h1 data-test="page-title">{{ pageTitle }}</h1>
        </div>

        <div class="topbar-actions">
          <div class="user-chip" data-test="user-chip">
            <span class="user-dot"></span>
            <div>
              <strong data-test="user-display-name">{{ currentUser.displayName }}</strong>
              <small data-test="user-role">{{ currentUser.roleLabel }}</small>
            </div>
          </div>
          <button class="ghost-action" data-test="logout-button" type="button" @click="handleLogout">
            退出
          </button>
        </div>
      </header>

      <WorkspaceTabs
        :tabs="openTabs"
        :active-key="activePage"
        @select="selectTab"
        @close="closeTab"
      />

      <div class="workspace-body">
        <template v-for="tab in openTabs" :key="tab.key">
          <div
            v-show="activePage === tab.key"
            class="tab-panel"
            :data-test="`tab-panel-${tab.key}`"
          >
            <section v-if="tab.key === 'dashboard'" aria-label="首页指标">
        <form class="dashboard-filter-bar" data-test="dashboard-month-bar" @submit.prevent="handleDashboardQuery">
          <label>
            统计月份
            <input
              v-model="dashboardMonthFrom"
              type="month"
              data-test="dashboard-month-from"
            >
          </label>
          <span class="dashboard-month-separator" aria-hidden="true">至</span>
          <label class="dashboard-month-end-label">
            <span class="visually-hidden">结束月份</span>
            <input
              v-model="dashboardMonthTo"
              type="month"
              data-test="dashboard-month-to"
            >
          </label>
          <button
            class="primary-action dashboard-query-button"
            type="submit"
            data-test="dashboard-query-button"
            :disabled="dashboardLoading"
          >
            {{ dashboardLoading ? "查询中..." : "查询" }}
          </button>
          <p v-if="!dashboardExpenseEditable" class="dashboard-month-hint">跨月查询时费用项为各月合计，暂不支持录入</p>
        </form>

        <section class="panel dashboard-sales-groups" data-test="dashboard-sales-group-statistics">
          <div class="panel-head compact-head">
            <div>
              <h2>销售组维度统计查询</h2>
              <p>按销售组汇总订单金额、采购成本和费用，费用项录入后自动计算净利润。</p>
            </div>
            <button
              class="ghost-action"
              type="button"
              data-test="dashboard-sales-group-export-button"
              :disabled="dashboardExporting"
              @click="handleDashboardExport"
            >
              {{ dashboardExporting ? "导出中..." : "导出Excel" }}
            </button>
          </div>
          <p v-if="dashboardExpenseError" class="page-error">{{ dashboardExpenseError }}</p>
          <p v-if="dashboardLoading" class="page-hint">正在加载销售组统计…</p>
          <div class="table-wrap dashboard-sales-group-wrap">
            <table class="dashboard-sales-group-table">
              <thead>
                <tr>
                  <th v-for="column in dashboardStatisticColumns" :key="column.key">
                    <span class="dashboard-th-label">
                      <span>{{ column.label }}</span>
                      <span
                        class="dashboard-help"
                        tabindex="0"
                        aria-label="field rule"
                        @mouseenter="showDashboardTooltip(column.description, $event)"
                        @mousemove="moveDashboardTooltip"
                        @mouseleave="hideDashboardTooltip"
                        @focus="focusDashboardTooltip(column.description, $event)"
                        @blur="hideDashboardTooltip"
                      >?</span>
                    </span>
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr v-if="!dashboardLoading && !dashboardData?.salesGroupStatistics?.length">
                  <td colspan="17" class="empty-row">暂无销售组统计数据</td>
                </tr>
                <tr v-for="row in dashboardData?.salesGroupStatistics ?? []" :key="row.salesGroup">
                  <td class="dashboard-group-name">{{ row.salesGroup }}</td>
                  <td>{{ formatDashboardNumber(row.annualRevenue) }}</td>
                  <td>{{ formatDashboardNumber(row.monthlyRevenue) }}</td>
                  <td>{{ formatDashboardNumber(row.annualOrderAmount) }}</td>
                  <td>{{ formatDashboardNumber(row.monthlyOrderAmount) }}</td>
                  <td>{{ formatDashboardNumber(row.totalOrderQuantity) }}</td>
                  <td>{{ formatDashboardNumber(row.monthlyOrderQuantity) }}</td>
                  <td>{{ formatDashboardNumber(row.pendingOrderCount) }}</td>
                  <td>{{ formatDashboardNumber(row.monthlyInvoicedPurchaseCost) }}</td>
                  <td>{{ formatDashboardNumber(row.difference) }}</td>
                  <td v-for="field in dashboardExpenseFields" :key="field.key">
                    <input
                      v-if="field.editable && dashboardExpenseEditable"
                      class="dashboard-expense-input"
                      type="text"
                      inputmode="decimal"
                      :value="row[field.key]"
                      :disabled="dashboardExpenseSaving[row.salesGroup]"
                      @input="updateDashboardExpense(row, field.key, $event.target.value)"
                      @change="saveDashboardExpense(row)"
                    />
                    <span v-else>{{ formatDashboardNumber(row[field.key]) }}</span>
                  </td>
                  <td>{{ formatDashboardNumber(row.netProfit) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <div
            v-if="dashboardTooltip"
            class="dashboard-tooltip"
            :style="{ left: `${dashboardTooltip.x}px`, top: `${dashboardTooltip.y}px` }"
            role="tooltip"
          >
            {{ dashboardTooltip.text }}
          </div>
        </section>

        <CommissionPage
          v-if="showCommissionPanel"
          :order-month="dashboardAppliedMonthFrom"
          :order-month-to="dashboardAppliedMonthTo"
          hide-summary-totals
          hide-empty-row
        />
            </section>

            <OrderLinesPage
              v-else-if="tab.key === 'order-lines'"
              :user-role="currentUser.role"
              :focus-target="orderLineFocusTarget"
            />

            <NoOrderDeliveriesPage v-else-if="tab.key === 'no-order-deliveries'" :current-user="currentUser" />

            <InvoiceInfosPage
              v-else-if="tab.key === 'invoice-infos'"
              @open-order-line="handleInvoiceOrderJump"
            />

            <SkuPage v-else-if="tab.key === 'sku'" />

            <SuppliersPage v-else-if="tab.key === 'suppliers'" />

            <CustomersPage v-else-if="tab.key === 'customers'" />

            <SalesGroupInfosPage v-else-if="tab.key === 'sales-group-infos'" />

            <SalesGroupPeoplePage v-else-if="tab.key === 'sales-group-people'" />

            <UsersPage v-else-if="tab.key === 'users'" />

            <OperationLogsPage v-else-if="tab.key === 'operation-logs'" />

            <section v-else class="empty-card">
              <p class="eyebrow">当前模块</p>
              <h2>{{ tab.label }}</h2>
              <p>本阶段先搭建核心入口，后续按 Issues 逐步补齐资料维护、订单导入、状态流转和提成结算。</p>
            </section>
          </div>
        </template>
      </div>
    </section>
  </main>

  <ConfirmDialog />
  <AlertDialog />
</template>
