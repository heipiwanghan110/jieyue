<script setup>
import { computed, ref } from "vue";

const props = defineProps({
  filters: {
    type: Object,
    required: true,
  },
  customers: {
    type: Array,
    default: () => [],
  },
  statusOptions: {
    type: Array,
    default: () => [],
  },
  invoiceCompletionOptions: {
    type: Array,
    default: () => [],
  },
});

const emit = defineEmits(["search", "reset"]);

const FILTER_DIMENSIONS = [
  { key: "customerId", label: "客户", type: "customer" },
  { key: "orderNo", label: "PO 号", type: "text", placeholder: "输入 PO1 / PO2 / PO3", dataTest: "orders-search-po" },
  { key: "productId", label: "商品 ID", type: "text", placeholder: "输入商品 ID", dataTest: "orders-search-product-id" },
  { key: "productName", label: "商品名称", type: "text", placeholder: "输入商品名称", dataTest: "orders-search-product-name" },
  { key: "model", label: "商品型号", type: "text", placeholder: "输入商品型号", dataTest: "orders-search-model" },
  { key: "brand", label: "品牌", type: "text", placeholder: "输入品牌", dataTest: "orders-search-brand" },
  { key: "status", label: "状态", type: "status" },
  { key: "invoiceCompletionStatus", label: "是否已完成开票", type: "invoiceCompletion" },
  {
    key: "orderDate",
    label: "下单日期",
    type: "dateRange",
    fromKey: "orderDateFrom",
    toKey: "orderDateTo",
  },
  {
    key: "invoiceDate",
    label: "开票日期",
    type: "dateRange",
    fromKey: "invoiceDateFrom",
    toKey: "invoiceDateTo",
  },
];

const linkedFilterDimension = ref("");

const hasDimensionSelected = computed(() => (
  FILTER_DIMENSIONS.some((item) => item.key === linkedFilterDimension.value)
));

const currentDimension = computed(() => (
  FILTER_DIMENSIONS.find((item) => item.key === linkedFilterDimension.value) || null
));

const valueFieldClass = computed(() => {
  if (!currentDimension.value) {
    return "is-placeholder";
  }
  if (currentDimension.value.type === "dateRange") {
    return "is-date-range";
  }
  if (currentDimension.value.type === "text") {
    return "is-text";
  }
  return "is-select";
});

function optionLabel(options, value) {
  if (!value) {
    return "";
  }
  return options.find((item) => item.value === value)?.label || String(value);
}

function customerLabel(customerId) {
  if (!customerId) {
    return "";
  }
  return props.customers.find((item) => String(item.id) === String(customerId))?.customerName || customerId;
}

function formatDateRange(from, to) {
  if (from && to) {
    return from === to ? from : `${from} 至 ${to}`;
  }
  if (from) {
    return `${from} 起`;
  }
  if (to) {
    return `${to} 止`;
  }
  return "";
}

const activeFilterTags = computed(() => {
  const tags = [];
  if (props.filters.customerId) {
    tags.push({
      key: "customerId",
      label: "客户",
      text: customerLabel(props.filters.customerId),
      clear: () => { props.filters.customerId = ""; },
    });
  }
  if (props.filters.orderNo?.trim()) {
    tags.push({
      key: "orderNo",
      label: "PO 号",
      text: props.filters.orderNo.trim(),
      clear: () => { props.filters.orderNo = ""; },
    });
  }
  if (props.filters.productId?.trim()) {
    tags.push({
      key: "productId",
      label: "商品 ID",
      text: props.filters.productId.trim(),
      clear: () => { props.filters.productId = ""; },
    });
  }
  if (props.filters.productName?.trim()) {
    tags.push({
      key: "productName",
      label: "商品名称",
      text: props.filters.productName.trim(),
      clear: () => { props.filters.productName = ""; },
    });
  }
  if (props.filters.model?.trim()) {
    tags.push({
      key: "model",
      label: "商品型号",
      text: props.filters.model.trim(),
      clear: () => { props.filters.model = ""; },
    });
  }
  if (props.filters.brand?.trim()) {
    tags.push({
      key: "brand",
      label: "品牌",
      text: props.filters.brand.trim(),
      clear: () => { props.filters.brand = ""; },
    });
  }
  if (props.filters.status) {
    tags.push({
      key: "status",
      label: "状态",
      text: optionLabel(props.statusOptions, props.filters.status),
      clear: () => { props.filters.status = ""; },
    });
  }
  if (props.filters.invoiceCompletionStatus) {
    tags.push({
      key: "invoiceCompletionStatus",
      label: "是否已完成开票",
      text: props.filters.invoiceCompletionStatus,
      clear: () => { props.filters.invoiceCompletionStatus = ""; },
    });
  }
  const orderDateText = formatDateRange(props.filters.orderDateFrom, props.filters.orderDateTo);
  if (orderDateText) {
    tags.push({
      key: "orderDate",
      label: "下单日期",
      text: orderDateText,
      clear: () => {
        props.filters.orderDateFrom = "";
        props.filters.orderDateTo = "";
      },
    });
  }
  const invoiceDateText = formatDateRange(props.filters.invoiceDateFrom, props.filters.invoiceDateTo);
  if (invoiceDateText) {
    tags.push({
      key: "invoiceDate",
      label: "开票日期",
      text: invoiceDateText,
      clear: () => {
        props.filters.invoiceDateFrom = "";
        props.filters.invoiceDateTo = "";
      },
    });
  }
  return tags;
});

function handleReset() {
  linkedFilterDimension.value = "";
  emit("reset");
}

function removeTag(tag) {
  tag.clear();
  emit("search");
}

defineExpose({
  setDimension(key) {
    if (FILTER_DIMENSIONS.some((item) => item.key === key)) {
      linkedFilterDimension.value = key;
    }
  },
  resetDimension() {
    linkedFilterDimension.value = "";
  },
});
</script>

<template>
  <div class="order-lines-linked-filter-wrap" data-test="orders-linked-filter">
    <div class="order-lines-linked-filter">
      <div class="order-lines-linked-filter-group">
        <span class="order-lines-linked-filter-label">查询条件</span>
        <div class="order-lines-linked-filter-row">
          <select
            v-model="linkedFilterDimension"
            class="order-lines-linked-filter-dimension-select"
            data-test="orders-search-dimension"
          >
            <option value="">请选择</option>
            <option v-for="dimension in FILTER_DIMENSIONS" :key="dimension.key" :value="dimension.key">
              {{ dimension.label }}
            </option>
          </select>

          <div
            class="order-lines-linked-filter-value"
            :class="valueFieldClass"
          >
            <input
              v-if="!hasDimensionSelected"
              data-test="orders-search-placeholder"
              type="text"
              disabled
              placeholder="请先选择查询条件"
            >

            <template v-else-if="currentDimension.type === 'customer'">
              <select v-model="filters.customerId" data-test="orders-search-customer">
                <option value="">全部客户</option>
                <option v-for="customer in customers" :key="customer.id" :value="String(customer.id)">
                  {{ customer.customerName }}
                </option>
              </select>
            </template>

            <template v-else-if="currentDimension.type === 'text'">
              <input
                v-model="filters[currentDimension.key]"
                :data-test="currentDimension.dataTest || `orders-search-${currentDimension.key}`"
                type="text"
                :placeholder="currentDimension.placeholder"
              >
            </template>

            <template v-else-if="currentDimension.type === 'status'">
              <select v-model="filters.status" data-test="orders-search-status">
                <option v-for="option in statusOptions" :key="option.value" :value="option.value">
                  {{ option.label }}
                </option>
              </select>
            </template>

            <template v-else-if="currentDimension.type === 'invoiceCompletion'">
              <select v-model="filters.invoiceCompletionStatus" data-test="orders-search-invoice-completion">
                <option v-for="option in invoiceCompletionOptions" :key="option.value" :value="option.value">
                  {{ option.label }}
                </option>
              </select>
            </template>

            <template v-else-if="currentDimension.type === 'dateRange'">
              <div class="order-lines-linked-date-range">
                <input
                  v-if="currentDimension.key === 'orderDate'"
                  v-model="filters.orderDateFrom"
                  data-test="orders-search-order-date-from"
                  type="date"
                  aria-label="开始日期"
                >
                <input
                  v-else
                  v-model="filters.invoiceDateFrom"
                  data-test="orders-search-invoice-date-from"
                  type="date"
                  aria-label="开始日期"
                >
                <span class="order-lines-linked-date-sep">至</span>
                <input
                  v-if="currentDimension.key === 'orderDate'"
                  v-model="filters.orderDateTo"
                  data-test="orders-search-order-date-to"
                  type="date"
                  aria-label="结束日期"
                >
                <input
                  v-else
                  v-model="filters.invoiceDateTo"
                  data-test="orders-search-invoice-date-to"
                  type="date"
                  aria-label="结束日期"
                >
              </div>
            </template>
          </div>

          <div class="order-lines-linked-filter-actions">
            <button
              class="primary-action order-lines-filter-btn"
              data-test="orders-search-submit"
              type="submit"
            >
              查询
            </button>
            <button
              class="ghost-action order-lines-filter-btn"
              data-test="orders-reset-button"
              type="button"
              @click="handleReset"
            >
              重置
            </button>
            <slot name="after-reset" />
          </div>
        </div>
      </div>
    </div>

    <div v-if="activeFilterTags.length" class="order-lines-active-filters" data-test="orders-active-filters">
      <span class="order-lines-active-filters-label">已选条件</span>
      <button
        v-for="tag in activeFilterTags"
        :key="tag.key"
        class="order-lines-filter-tag"
        type="button"
        :data-test="`orders-active-filter-${tag.key}`"
        @click="removeTag(tag)"
      >
        <span>{{ tag.label }}：{{ tag.text }}</span>
        <span aria-hidden="true">×</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
.order-lines-linked-filter-wrap {
  display: grid;
  gap: 8px;
  min-width: 0;
  width: 100%;
}

.order-lines-linked-filter {
  min-width: 0;
}

.order-lines-linked-filter-group {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.order-lines-linked-filter-label,
.order-lines-active-filters-label {
  font-size: 12px;
  font-weight: 700;
  color: var(--jy-text-primary);
  line-height: 1.2;
}

.order-lines-linked-filter-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.order-lines-linked-filter-dimension-select {
  flex: 0 0 132px;
  width: 132px;
  min-width: 120px;
  height: 38px;
  padding: 0 12px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: var(--jy-input-radius);
  background: #fff;
  color: var(--jy-text-primary);
  font: inherit;
}

.order-lines-linked-filter-value {
  display: flex;
  align-items: center;
  flex: 0 1 auto;
  min-width: 0;
}

.order-lines-linked-filter-value.is-placeholder {
  width: min(100%, 280px);
}

.order-lines-linked-filter-value.is-text {
  width: min(100%, 260px);
}

.order-lines-linked-filter-value.is-select {
  width: min(100%, 200px);
}

.order-lines-linked-filter-value.is-date-range {
  width: min(100%, 320px);
}

.order-lines-linked-filter-dimension-select:focus-visible,
.order-lines-linked-filter-value :deep(select:focus-visible),
.order-lines-linked-filter-value :deep(input:focus-visible) {
  outline: 2px solid var(--jy-focus);
  outline-offset: 1px;
  border-color: rgba(79, 155, 115, 0.35);
}

.order-lines-linked-filter-value :deep(select),
.order-lines-linked-filter-value :deep(input[type="text"]),
.order-lines-linked-filter-value :deep(input[type="date"]) {
  width: 100%;
  height: 38px;
  padding: 0 12px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: var(--jy-input-radius);
  background: #fff;
  color: var(--jy-text-primary);
  font: inherit;
  box-sizing: border-box;
}

.order-lines-linked-filter-value :deep(input:disabled) {
  background: rgba(247, 250, 248, 0.92);
  color: var(--jy-text-muted);
  cursor: not-allowed;
}

.order-lines-linked-date-range {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  gap: 6px;
  align-items: center;
  width: 100%;
}

.order-lines-linked-date-sep {
  color: var(--jy-text-muted);
  font-size: 12px;
}

.order-lines-linked-filter-actions {
  display: inline-flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 8px;
  flex: 0 0 auto;
}

.order-lines-filter-btn {
  flex: 0 0 auto;
  min-width: 68px;
  min-height: 38px;
  height: 38px;
  padding: 0 14px;
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
}

.order-lines-active-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.order-lines-filter-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--jy-text-primary);
  font-size: 12px;
  cursor: pointer;
}

.order-lines-filter-tag:hover {
  border-color: rgba(217, 141, 50, 0.35);
  background: rgba(217, 141, 50, 0.08);
}
</style>
