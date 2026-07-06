<script setup>

import { computed, ref, watch } from "vue";

import { exportCommissionReport, fetchCommissionReport } from "../api/commission";

const props = defineProps({
  hideSummaryTotals: {
    type: Boolean,
    default: false,
  },
  orderMonth: {
    type: String,
    default: "",
  },
  orderMonthTo: {
    type: String,
    default: "",
  },
  hideEmptyRow: {
    type: Boolean,
    default: false,
  },
});

const localOrderMonthFrom = ref(new Date().toISOString().slice(0, 7));
const localOrderMonthTo = ref(new Date().toISOString().slice(0, 7));
const activeOrderMonthFrom = computed(() => props.orderMonth || localOrderMonthFrom.value);
const activeOrderMonthTo = computed(() => props.orderMonthTo || props.orderMonth || localOrderMonthTo.value);
const showOrderMonthPicker = computed(() => !props.orderMonth);
const report = ref(null);
const loading = ref(false);
const pageError = ref("");
const actionMessage = ref("");

const details = computed(() => report.value?.details ?? []);

const emptyDetailsText = computed(() => "该下单月份区间暂无提成数据");

function commissionMonthRange() {
  return {
    monthFrom: activeOrderMonthFrom.value,
    monthTo: activeOrderMonthTo.value,
  };
}

function normalizeLocalOrderMonthRange() {
  if (localOrderMonthFrom.value > localOrderMonthTo.value) {
    const swappedFrom = localOrderMonthTo.value;
    localOrderMonthTo.value = localOrderMonthFrom.value;
    localOrderMonthFrom.value = swappedFrom;
  }
}

function syncLocalOrderMonthToPicker() {
  localOrderMonthTo.value = localOrderMonthFrom.value;
}

function formatCount(value) {
  if (value == null) {
    return "—";
  }
  return Number(value).toLocaleString("zh-CN");
}

function formatMoney(value) {
  if (value == null) {
    return "—";
  }
  return `¥${Number(value).toLocaleString("zh-CN", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

function rowKey(detail) {
  return `${detail.assignee || ""}\u0001${detail.salesGroup || ""}`;
}

async function loadReport() {
  const { monthFrom, monthTo } = commissionMonthRange();
  if (!monthFrom || !monthTo) {
    report.value = null;
    return;
  }

  loading.value = true;
  pageError.value = "";
  actionMessage.value = "";

  try {
    report.value = await fetchCommissionReport({ monthFrom, monthTo });
  } catch (error) {
    pageError.value = error.message || "加载提成报表失败";
    report.value = null;
  } finally {
    loading.value = false;
  }
}

async function handleExport() {
  const { monthFrom, monthTo } = commissionMonthRange();
  if (!monthFrom || !monthTo) {
    return;
  }

  actionMessage.value = "";
  try {
    await exportCommissionReport({ monthFrom, monthTo });
    actionMessage.value = "导出成功";
  } catch (error) {
    actionMessage.value = error.message || "导出失败";
  }
}

watch([activeOrderMonthFrom, activeOrderMonthTo], () => {
  loadReport();
}, { immediate: true });

watch(localOrderMonthFrom, () => {
  if (showOrderMonthPicker.value) {
    syncLocalOrderMonthToPicker();
  }
});

</script>

<template>
  <section class="panel" data-test="commission-page">
    <div class="panel-head">
      <div>
        <h2>提成结算</h2>
        <p>按订单行台账下单日期按月或跨月实时统计，以 SKU 提成人员和订单销售组分组汇总提成金额；不统计订单现况为客户取消的订单。</p>
      </div>
      <div class="actions-row">
        <button
          class="ghost-action"
          data-test="commission-export-button"
          type="button"
          :disabled="!activeOrderMonthFrom || !activeOrderMonthTo || loading"
          @click="handleExport"
        >
          导出Excel
        </button>
      </div>
    </div>

    <div v-if="showOrderMonthPicker || !hideSummaryTotals" class="settlement-bar" data-test="commission-summary">
      <label v-if="showOrderMonthPicker">
        下单月份
        <input
          v-model="localOrderMonthFrom"
          type="month"
          data-test="commission-order-month"
          @change="normalizeLocalOrderMonthRange"
        >
      </label>
      <div v-if="!hideSummaryTotals">
        <span>已开票金额</span>
        <strong data-test="commission-total-invoiced">{{ formatMoney(report?.totalInvoicedAmount) }}</strong>
      </div>
      <div v-if="!hideSummaryTotals">
        <span>销售提成</span>
        <strong data-test="commission-total-commission">{{ formatMoney(report?.totalCommission) }}</strong>
      </div>
    </div>

    <p v-if="actionMessage" class="page-hint" data-test="commission-action-message">{{ actionMessage }}</p>
    <p v-if="pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="loading" class="page-hint">正在加载提成数据…</p>

    <div class="table-wrap">
      <table data-test="commission-details-table">
        <thead>
          <tr>
            <th>担当</th>
            <th>订单销售组</th>
            <th>订单数量</th>
            <th>订单金额</th>
            <th>已开票金额</th>
            <th>提成金额</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!hideEmptyRow && !loading && details.length === 0">
            <td colspan="6" class="empty-row">
              {{ emptyDetailsText }}
            </td>
          </tr>
          <tr v-for="detail in details" :key="rowKey(detail)">
            <td>{{ detail.assignee || "—" }}</td>
            <td>{{ detail.salesGroup || "—" }}</td>
            <td>{{ formatCount(detail.orderCount) }}</td>
            <td>{{ formatMoney(detail.orderAmount) }}</td>
            <td>{{ formatMoney(detail.invoicedAmount) }}</td>
            <td>{{ formatMoney(detail.commissionAmount) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
