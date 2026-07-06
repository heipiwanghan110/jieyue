<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import {
  cancelInvoiceInfo,
  createInvoiceInfo,
  deleteInvoiceInfos,
  downloadInvoiceInfoTemplate,
  exportInvoiceInfos,
  fetchInvoiceInfos,
  getInvoiceInfo,
  importInvoiceInfos,
  updateInvoiceInfo,
} from "../api/invoiceInfos";
import { fetchOrderLines } from "../api/orders";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { formatAmountPreview, roundAmount, taxInclusiveAmount } from "../lib/pricing";
import { showConfirm } from "../lib/confirm";

const FIXED_TAX_RATE_LABEL = "113%";
const INVOICE_STATUS_CANCELLED = "CUSTOMER_CANCELLED";

function isInvoiceCancelled(record) {
  return record?.status === INVOICE_STATUS_CANCELLED;
}

function invoiceStatusClass(status) {
  if (status === "ORDER_LINKED") {
    return "green";
  }
  if (status === INVOICE_STATUS_CANCELLED) {
    return "gray";
  }
  return "amber";
}

const emit = defineEmits(["open-order-line"]);

const records = ref([]);
const selectedIds = ref([]);
const loading = ref(false);
const pageError = ref("");

const formVisible = ref(false);
const formMode = ref("create");
const formError = ref("");
const formSubmitting = ref(false);
const editingId = ref(null);

const importing = ref(false);
const importMessage = ref("");
const importErrors = ref([]);
const importFileRef = ref(null);

const orderLinePickerVisible = ref(false);
const orderLineOptions = ref([]);
const orderLineOptionsLoading = ref(false);
const orderLinePickerSelectedId = ref("");
const orderLinePickerFilters = reactive({
  orderNo: "",
  productId: "",
});
const orderLinePickerPagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const filters = reactive({
  orderNo: "",
  productId: "",
  productName: "",
  status: "",
});

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;
const invoiceAdvancedFieldOptions = [
  { value: "invoiceDate", label: "开票日", type: "dateRange" },
  { value: "orderNo", label: "订单号", type: "text" },
  { value: "productId", label: "商品ID", type: "text" },
  { value: "productName", label: "商品名称", type: "text" },
  { value: "brand", label: "品牌", type: "text" },
  { value: "model", label: "商品型号", type: "text" },
  { value: "quantity", label: "订单数量", type: "number" },
  { value: "unit", label: "单位", type: "text" },
  { value: "salesPrice", label: "销售未税单价", type: "number" },
  { value: "salesPriceTaxInclusive", label: "销售含税单价", type: "number" },
  { value: "salesAmount", label: "销售未税总价", type: "number" },
  { value: "salesAmountTaxInclusive", label: "销售含税总价", type: "number" },
  { value: "taxRate", label: "税率", type: "number" },
  { value: "status", label: "状态", type: "select" },
  { value: "recordDate", label: "创建日期", type: "dateRange" },
  { value: "updatedAt", label: "操作日期", type: "dateRange" },
  { value: "createdBy", label: "创建人", type: "text" },
];
const invoiceStatusOptions = [
  { value: "ORDER_LINKED", label: "已关联订单" },
  { value: "UNLINKED", label: "未关联订单" },
  { value: INVOICE_STATUS_CANCELLED, label: "客户取消开票" },
];
const advancedPanelVisible = ref(false);
const advancedConditions = ref([]);

const activeAdvancedConditions = computed(() => (
  advancedConditions.value
    .map((condition) => normalizeAdvancedCondition(condition))
    .filter((condition) => condition.field && condition.value)
));

function currentDateInputValue() {
  return formatDateTime(new Date());
}

function toDateTimeValue(value) {
  if (!value) {
    return "";
  }
  return String(value).replace("T", " ");
}

function formatDateTime(value) {
  if (!value) {
    return "";
  }
  if (value instanceof Date) {
    const parts = new Intl.DateTimeFormat("zh-CN", {
      timeZone: "Asia/Shanghai",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
      hour12: false,
    }).formatToParts(value).reduce((result, part) => {
      result[part.type] = part.value;
      return result;
    }, {});
    return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}:${parts.second}`;
  }
  const text = String(value).replace("T", " ").replace(/\.\d+$/, "");
  const match = text.match(/^(\d{4}-\d{2}-\d{2})[ T](\d{2}):(\d{2})(?::(\d{2}))?/);
  if (match) {
    return `${match[1]} ${match[2]}:${match[3]}:${match[4] || "00"}`;
  }
  return text;
}

function getAdvancedFieldOption(field) {
  return invoiceAdvancedFieldOptions.find((option) => option.value === field) || invoiceAdvancedFieldOptions[0];
}

function getAdvancedInputType(condition) {
  return getAdvancedFieldOption(condition.field)?.type || "text";
}

function normalizeAdvancedCondition(condition) {
  const option = getAdvancedFieldOption(condition.field);
  if (option?.type === "dateRange") {
    const from = String(condition.valueFrom ?? "").trim();
    const to = String(condition.valueTo ?? "").trim();
    return {
      field: condition.field,
      value: from || to ? `${from}~${to}` : "",
    };
  }
  return {
    field: condition.field,
    value: String(condition.value ?? "").trim(),
  };
}

function advancedSelectOptions(field) {
  if (field === "status") {
    return invoiceStatusOptions;
  }
  return [];
}

function resetAdvancedConditionValue(condition) {
  condition.value = "";
  condition.valueFrom = "";
  condition.valueTo = "";
}

function addAdvancedCondition() {
  advancedConditions.value = [
    ...advancedConditions.value,
    { field: invoiceAdvancedFieldOptions[0]?.value || "", value: "", valueFrom: "", valueTo: "" },
  ];
}

function removeAdvancedCondition(index) {
  advancedConditions.value = advancedConditions.value.filter((_, itemIndex) => itemIndex !== index);
}

function clearAdvancedConditions() {
  advancedConditions.value = [];
}

function toggleAdvancedPanel() {
  advancedPanelVisible.value = !advancedPanelVisible.value;
  if (advancedPanelVisible.value && advancedConditions.value.length === 0) {
    addAdvancedCondition();
  }
}

function applyAdvancedConditions() {
  advancedPanelVisible.value = false;
  handleSearch();
}

const emptyForm = () => ({
  recordDate: currentDateInputValue(),
  orderNo: "",
  productId: "",
  productName: "",
  brand: "",
  model: "",
  quantity: "",
  unit: "",
  salesPrice: "",
  salesPriceTaxInclusive: "",
  salesAmount: "",
  salesAmountTaxInclusive: "",
  invoiceDate: "",
});

const form = reactive(emptyForm());

const showListSection = computed(() => !formVisible.value);
const visibleIds = computed(() => records.value.map((record) => record.id));
const isAllVisibleSelected = computed(() => (
  visibleIds.value.length > 0 && visibleIds.value.every((id) => selectedIds.value.includes(id))
));
const selectedCancellableIds = computed(() => (
  records.value
    .filter((record) => selectedIds.value.includes(record.id) && !isInvoiceCancelled(record))
    .map((record) => record.id)
));
const canCancelSelected = computed(() => selectedCancellableIds.value.length > 0);
const orderLinePickerSelected = computed(() => (
  orderLineOptions.value.find((line) => String(line.id) === String(orderLinePickerSelectedId.value)) || null
));

function parseInputNumber(value) {
  if (value == null || value === "") {
    return null;
  }
  const num = Number(value);
  return Number.isNaN(num) ? null : num;
}

function recalculateSalesAmounts() {
  const salesPrice = parseInputNumber(form.salesPrice);
  const quantity = parseInputNumber(form.quantity);

  if (salesPrice == null) {
    form.salesPriceTaxInclusive = "";
    form.salesAmount = "";
    form.salesAmountTaxInclusive = "";
    return;
  }

  form.salesPriceTaxInclusive = formatAmountPreview(taxInclusiveAmount(salesPrice));

  if (quantity == null) {
    form.salesAmount = "";
    form.salesAmountTaxInclusive = "";
    return;
  }

  const salesAmount = roundAmount(quantity * salesPrice);
  form.salesAmount = formatAmountPreview(salesAmount);
  form.salesAmountTaxInclusive = formatAmountPreview(taxInclusiveAmount(salesAmount));
}

function buildOrderNoFromLine(line) {
  const po1 = (line.poNo1 || "").trim();
  const po2 = (line.poNo2 || "").trim();
  return `${po1}${po2}`;
}

function applyOrderLineToForm(line) {
  form.orderNo = buildOrderNoFromLine(line);
  form.productId = line.productId || "";
  form.productName = line.productName || "";
  form.brand = line.brand || "";
  form.model = line.model || "";
  form.quantity = line.quantity ?? "";
  form.unit = line.unit || "";
  form.salesPrice = line.salesPrice ?? "";
  recalculateSalesAmounts();
}

async function loadOrderLineOptions() {
  orderLineOptionsLoading.value = true;
  try {
    const result = await fetchOrderLines({
      orderNo: orderLinePickerFilters.orderNo,
      productId: orderLinePickerFilters.productId,
      page: orderLinePickerPagination.page,
      size: orderLinePickerPagination.size,
    });
    orderLineOptions.value = result.content || [];
    orderLinePickerPagination.page = result.page ?? 0;
    orderLinePickerPagination.size = result.size ?? DEFAULT_PAGE_SIZE;
    orderLinePickerPagination.totalPages = result.totalPages ?? 0;
    orderLinePickerPagination.totalElements = result.totalElements ?? 0;
    if (!orderLineOptions.value.some((line) => String(line.id) === String(orderLinePickerSelectedId.value))) {
      orderLinePickerSelectedId.value = "";
    }
  } catch (error) {
    orderLineOptions.value = [];
    orderLinePickerPagination.totalPages = 0;
    orderLinePickerPagination.totalElements = 0;
    formError.value = error.message || "加载订单行失败";
  } finally {
    orderLineOptionsLoading.value = false;
  }
}

async function openOrderLinePicker() {
  orderLinePickerFilters.orderNo = "";
  orderLinePickerFilters.productId = "";
  orderLinePickerPagination.page = 0;
  orderLinePickerSelectedId.value = "";
  orderLinePickerVisible.value = true;
  await loadOrderLineOptions();
  orderLinePickerSelectedId.value = "";
}

function closeOrderLinePicker() {
  orderLinePickerVisible.value = false;
  orderLinePickerSelectedId.value = "";
}

function selectOrderLineRow(line) {
  orderLinePickerSelectedId.value = String(line.id);
}

function confirmOrderLinePicker() {
  if (!orderLinePickerSelected.value) {
    return;
  }
  applyOrderLineToForm(orderLinePickerSelected.value);
  closeOrderLinePicker();
}

function searchOrderLinePicker() {
  orderLinePickerPagination.page = 0;
  orderLinePickerSelectedId.value = "";
  loadOrderLineOptions();
}

function goToOrderLinePickerPage(page) {
  orderLinePickerPagination.page = page;
  loadOrderLineOptions();
}

function resetForm() {
  Object.assign(form, emptyForm());
  formError.value = "";
  editingId.value = null;
  formMode.value = "create";
}

function openCreateForm() {
  resetForm();
  formVisible.value = true;
}

function applyInvoiceInfoToForm(record) {
  Object.assign(form, {
    recordDate: toDateTimeValue(record.recordDate),
    orderNo: record.orderNo || "",
    productId: record.productId || "",
    productName: record.productName || "",
    brand: record.brand || "",
    model: record.model || "",
    quantity: record.quantity ?? "",
    unit: record.unit || "",
    salesPrice: record.salesPrice ?? "",
    salesPriceTaxInclusive: record.salesPriceTaxInclusive ?? "",
    salesAmount: record.salesAmount ?? "",
    salesAmountTaxInclusive: record.salesAmountTaxInclusive ?? "",
    invoiceDate: record.invoiceDate || "",
  });
}

async function openEditForm(recordOrId) {
  resetForm();
  formMode.value = "edit";
  const fallbackRecord = typeof recordOrId === "object" && recordOrId !== null ? recordOrId : null;
  const id = fallbackRecord?.id ?? recordOrId;
  editingId.value = id;
  if (!id) {
    pageError.value = "开票信息记录缺少ID，无法编辑";
    return;
  }
  try {
    const record = await getInvoiceInfo(id);
    applyInvoiceInfoToForm(record);
    formVisible.value = true;
  } catch (error) {
    if (fallbackRecord) {
      applyInvoiceInfoToForm(fallbackRecord);
      formVisible.value = true;
      pageError.value = "";
      return;
    }
    pageError.value = error.message || "加载开票信息详情失败";
  }
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

function parseOptionalNumber(value) {
  if (value == null || value === "") {
    return null;
  }
  return Number(value);
}

function payloadFromForm() {
  const payload = {
    orderNo: form.orderNo.trim(),
    productId: form.productId.trim(),
    productName: form.productName.trim(),
    brand: form.brand.trim(),
    model: form.model.trim(),
    quantity: parseOptionalNumber(form.quantity),
    unit: form.unit.trim(),
    salesPrice: parseOptionalNumber(form.salesPrice),
    salesPriceTaxInclusive: parseOptionalNumber(form.salesPriceTaxInclusive),
    salesAmount: parseOptionalNumber(form.salesAmount),
    salesAmountTaxInclusive: parseOptionalNumber(form.salesAmountTaxInclusive),
    invoiceDate: form.invoiceDate || null,
  };
  return payload;
}

function validateForm() {
  if (!form.productName.trim()) {
    return "商品名称不能为空";
  }
  return "";
}

async function handleSubmit() {
  const error = validateForm();
  if (error) {
    formError.value = error;
    return;
  }
  formSubmitting.value = true;
  formError.value = "";
  try {
    const payload = payloadFromForm();
    if (formMode.value === "edit" && editingId.value) {
      await updateInvoiceInfo(editingId.value, payload);
    } else {
      await createInvoiceInfo(payload);
    }
    closeForm();
    await loadRecords();
  } catch (submitError) {
    formError.value = submitError.message || "保存失败";
  } finally {
    formSubmitting.value = false;
  }
}

async function loadRecords() {
  loading.value = true;
  pageError.value = "";
  try {
    const result = await fetchInvoiceInfos({
      page: pagination.page,
      size: pagination.size,
      orderNo: filters.orderNo,
      productId: filters.productId,
      productName: filters.productName,
      status: filters.status,
      advancedConditions: activeAdvancedConditions.value,
    });
    records.value = result.content || [];
    pagination.totalPages = result.totalPages ?? 0;
    pagination.totalElements = result.totalElements ?? 0;
    selectedIds.value = selectedIds.value.filter((id) => records.value.some((record) => record.id === id));
  } catch (error) {
    pageError.value = error.message || "加载失败";
    records.value = [];
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  pagination.page = 0;
  loadRecords();
}

function resetSearch() {
  filters.orderNo = "";
  filters.productId = "";
  filters.productName = "";
  filters.status = "";
  advancedConditions.value = [];
  advancedPanelVisible.value = false;
  handleSearch();
}

function toggleSelect(id) {
  if (selectedIds.value.includes(id)) {
    selectedIds.value = selectedIds.value.filter((selectedId) => selectedId !== id);
  } else {
    selectedIds.value = [...selectedIds.value, id];
  }
}

function toggleSelectAll() {
  if (isAllVisibleSelected.value) {
    selectedIds.value = selectedIds.value.filter((id) => !visibleIds.value.includes(id));
  } else {
    selectedIds.value = [...new Set([...selectedIds.value, ...visibleIds.value])];
  }
}

async function handleCancelSelected() {
  if (!selectedIds.value.length) {
    pageError.value = "请选择要取消开票的数据";
    return;
  }
  if (!selectedCancellableIds.value.length) {
    pageError.value = "所选记录均已取消开票";
    return;
  }
  const count = selectedCancellableIds.value.length;
  const confirmed = await showConfirm(`确定将选中的 ${count} 条开票信息标记为「客户取消开票」吗？`);
  if (!confirmed) {
    return;
  }
  pageError.value = "";
  try {
    for (const id of selectedCancellableIds.value) {
      await cancelInvoiceInfo(id);
    }
    selectedIds.value = [];
    await loadRecords();
  } catch (error) {
    pageError.value = error.message || "取消开票失败";
  }
}

async function handleDelete() {
  if (!selectedIds.value.length) {
    pageError.value = "请选择要删除的数据";
    return;
  }
  const confirmed = await showConfirm(`确定删除选中的 ${selectedIds.value.length} 条记录吗？`);
  if (!confirmed) {
    return;
  }
  try {
    await deleteInvoiceInfos(selectedIds.value);
    selectedIds.value = [];
    await loadRecords();
  } catch (error) {
    pageError.value = error.message || "删除失败";
  }
}

async function handleDownloadTemplate() {
  try {
    await downloadInvoiceInfoTemplate();
  } catch (error) {
    pageError.value = error.message || "下载模板失败";
  }
}

function openImportPicker() {
  importFileRef.value?.click();
}

async function handleImportFile(event) {
  const file = event.target.files?.[0];
  event.target.value = "";
  if (!file) {
    return;
  }
  importing.value = true;
  importMessage.value = "";
  importErrors.value = [];
  pageError.value = "";
  try {
    const result = await importInvoiceInfos(file);
    importMessage.value = `导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`;
    importErrors.value = result.errors || [];
    await loadRecords();
  } catch (error) {
    pageError.value = error.message || "导入失败";
  } finally {
    importing.value = false;
  }
}

async function handleExport() {
  try {
    await exportInvoiceInfos({
      orderNo: filters.orderNo,
      productId: filters.productId,
      productName: filters.productName,
      status: filters.status,
      advancedConditions: activeAdvancedConditions.value,
      ids: selectedIds.value,
    });
  } catch (error) {
    pageError.value = error.message || "导出失败";
  }
}

function formatNumber(value) {
  if (value == null || value === "") {
    return "";
  }
  return Number(value).toLocaleString("zh-CN", { maximumFractionDigits: 4 });
}

function formatTaxRate() {
  return FIXED_TAX_RATE_LABEL;
}

function formatOrderLineOrderNo(line) {
  const orderNo = buildOrderNoFromLine(line);
  return orderNo || "—";
}

function openLinkedOrderLine(record) {
  const orderNo = String(record?.orderNo || "").trim();
  if (!orderNo || !record?.orderLinked) {
    return;
  }
  emit("open-order-line", { orderNo });
}

function previousPage() {
  if (pagination.page > 0) {
    pagination.page -= 1;
    loadRecords();
  }
}

function nextPage() {
  if (pagination.page + 1 < pagination.totalPages) {
    pagination.page += 1;
    loadRecords();
  }
}

function changePageSize() {
  pagination.page = 0;
  loadRecords();
}

onMounted(async () => {
  await loadRecords();
});
</script>

<template>
  <section class="panel invoice-info-page" data-test="invoice-infos-page">
    <template v-if="showListSection">
      <form class="invoice-info-toolbar" @submit.prevent="handleSearch">
        <label>
          <span>订单号</span>
          <input v-model="filters.orderNo" placeholder="输入订单号" />
        </label>
        <label>
          <span>商品ID</span>
          <input v-model="filters.productId" placeholder="输入商品ID" />
        </label>
        <label>
          <span>商品名称</span>
          <input v-model="filters.productName" placeholder="输入商品名称" />
        </label>
        <label>
          <span>状态</span>
          <select v-model="filters.status">
            <option value="">全部</option>
            <option v-for="option in invoiceStatusOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <button class="primary-action" type="submit">查询</button>
        <button class="ghost-action" type="button" @click="resetSearch">重置</button>
        <button
          class="ghost-action invoice-info-advanced-trigger"
          type="button"
          data-test="invoice-info-advanced-search-toggle"
          @click="toggleAdvancedPanel"
        >
          高级查询<span v-if="activeAdvancedConditions.length">({{ activeAdvancedConditions.length }})</span>
        </button>
        <div v-if="advancedPanelVisible" class="invoice-info-advanced-panel" data-test="invoice-info-advanced-search-panel">
          <div class="invoice-info-advanced-head">
            <strong>高级查询</strong>
            <button class="invoice-info-icon-btn" type="button" aria-label="关闭高级查询" @click="advancedPanelVisible = false">×</button>
          </div>
          <div class="invoice-info-advanced-body">
            <div
              v-for="(condition, index) in advancedConditions"
              :key="index"
              class="invoice-info-advanced-condition"
            >
              <select
                v-model="condition.field"
                data-test="invoice-info-advanced-field"
                @change="resetAdvancedConditionValue(condition)"
              >
                <option v-for="field in invoiceAdvancedFieldOptions" :key="field.value" :value="field.value">
                  {{ field.label }}
                </option>
              </select>
              <div v-if="getAdvancedInputType(condition) === 'dateRange'" class="invoice-info-advanced-date-range">
                <input
                  v-model="condition.valueFrom"
                  data-test="invoice-info-advanced-date-from"
                  type="date"
                  aria-label="开始日期"
                  @keyup.enter="applyAdvancedConditions"
                >
                <span>至</span>
                <input
                  v-model="condition.valueTo"
                  data-test="invoice-info-advanced-date-to"
                  type="date"
                  aria-label="结束日期"
                  @keyup.enter="applyAdvancedConditions"
                >
              </div>
              <select
                v-else-if="getAdvancedInputType(condition) === 'select'"
                v-model="condition.value"
                data-test="invoice-info-advanced-value"
              >
                <option value="">请选择</option>
                <option
                  v-for="option in advancedSelectOptions(condition.field)"
                  :key="option.value"
                  :value="option.value"
                >
                  {{ option.label }}
                </option>
              </select>
              <input
                v-else
                v-model="condition.value"
                data-test="invoice-info-advanced-value"
                :type="getAdvancedInputType(condition) === 'number' ? 'number' : 'text'"
                :step="getAdvancedInputType(condition) === 'number' ? '0.0001' : undefined"
                placeholder="输入筛选值"
                @keyup.enter="applyAdvancedConditions"
              >
              <button
                class="ghost-action invoice-info-advanced-remove"
                type="button"
                data-test="invoice-info-advanced-remove"
                @click="removeAdvancedCondition(index)"
              >
                删除
              </button>
            </div>
            <p v-if="!advancedConditions.length" class="invoice-info-advanced-empty">暂无高级查询条件</p>
          </div>
          <div class="invoice-info-advanced-actions">
            <button class="ghost-action" type="button" data-test="invoice-info-advanced-add" @click="addAdvancedCondition">新增条件</button>
            <button class="ghost-action" type="button" data-test="invoice-info-advanced-clear" @click="clearAdvancedConditions">清空全部条件</button>
            <button class="ghost-action" type="button" @click="advancedPanelVisible = false">关闭</button>
            <button class="primary-action" type="button" data-test="invoice-info-advanced-confirm" @click="applyAdvancedConditions">确认</button>
          </div>
        </div>
        <button class="primary-action" type="button" data-test="invoice-info-create-button" @click="openCreateForm">录入</button>
        <button
          class="ghost-action"
          type="button"
          data-test="invoice-info-cancel-button"
          :disabled="!canCancelSelected"
          @click="handleCancelSelected"
        >
          取消开票
        </button>
        <button class="ghost-action" type="button" data-test="invoice-info-delete-button" @click="handleDelete">删除</button>
        <button class="ghost-action" type="button" data-test="invoice-info-template-button" @click="handleDownloadTemplate">下载导入模板</button>
        <button class="ghost-action" type="button" data-test="invoice-info-import-button" :disabled="importing" @click="openImportPicker">
          {{ importing ? "导入中…" : "导入" }}
        </button>
        <button class="ghost-action" type="button" data-test="invoice-info-export-button" @click="handleExport">导出</button>
        <input ref="importFileRef" class="hidden-file-input" type="file" accept=".xlsx,.xls" @change="handleImportFile" />
      </form>

      <p v-if="importMessage" class="page-hint">{{ importMessage }}</p>
      <ul v-if="importErrors.length" class="import-error-list">
        <li v-for="(error, index) in importErrors.slice(0, 5)" :key="index">
          第 {{ error.rowNum }} 行 {{ error.field }}：{{ error.message }}
        </li>
      </ul>

      <p v-if="pageError" class="page-error">{{ pageError }}</p>
      <p v-if="loading" class="page-hint">正在加载开票信息…</p>

      <div class="table-wrap invoice-info-table-wrap">
        <table class="invoice-info-table">
          <thead>
            <tr>
              <th><input type="checkbox" :checked="isAllVisibleSelected" @change="toggleSelectAll" /></th>
              <th>NO.</th>
              <th>开票日</th>
              <th>订单号</th>
              <th>商品ID</th>
              <th>商品名称</th>
              <th>品牌</th>
              <th>商品型号</th>
              <th>订单数量</th>
              <th>单位</th>
              <th>销售未税单价</th>
              <th>销售含税单价</th>
              <th>销售未税总价</th>
              <th>销售含税总价</th>
              <th>税率</th>
              <th>状态</th>
              <th>创建日期</th>
              <th>操作日期</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && !records.length">
              <td colspan="19" class="empty-row">暂无开票信息</td>
            </tr>
            <tr v-for="(record, index) in records" :key="record.id">
              <td><input type="checkbox" :checked="selectedIds.includes(record.id)" @change="toggleSelect(record.id)" /></td>
              <td>{{ pagination.page * pagination.size + index + 1 }}</td>
              <td>{{ record.invoiceDate || "—" }}</td>
              <td>
                <button
                  v-if="record.orderNo && record.orderLinked && !isInvoiceCancelled(record)"
                  class="invoice-info-order-link"
                  type="button"
                  :data-test="`invoice-info-order-link-${record.id}`"
                  @click="openLinkedOrderLine(record)"
                >
                  {{ record.orderNo }}
                </button>
                <template v-else>{{ record.orderNo || "—" }}</template>
              </td>
              <td>{{ record.productId }}</td>
              <td>{{ record.productName }}</td>
              <td>{{ record.brand }}</td>
              <td>{{ record.model }}</td>
              <td>{{ formatNumber(record.quantity) }}</td>
              <td>{{ record.unit }}</td>
              <td>{{ formatNumber(record.salesPrice) }}</td>
              <td>{{ formatNumber(record.salesPriceTaxInclusive) }}</td>
              <td>{{ formatNumber(record.salesAmount) }}</td>
              <td>{{ formatNumber(record.salesAmountTaxInclusive) }}</td>
              <td>{{ formatTaxRate() }}</td>
              <td><span class="tag" :class="invoiceStatusClass(record.status)">{{ record.statusLabel || "—" }}</span></td>
              <td>{{ formatDateTime(record.recordDate) }}</td>
              <td>{{ formatDateTime(record.updatedAt) }}</td>
              <td><button class="ghost-action table-action" type="button" @click="openEditForm(record)">编辑</button></td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="invoice-info-pagination">
        <button class="ghost-action" type="button" :disabled="pagination.page <= 0" @click="previousPage">上一页</button>
        <span>第 {{ pagination.page + 1 }} / {{ Math.max(pagination.totalPages, 1) }} 页（共 {{ pagination.totalElements }} 条）</span>
        <label>
          每页
          <select v-model.number="pagination.size" @change="changePageSize">
            <option v-for="size in pageSizeOptions" :key="size" :value="size">{{ size }} 条</option>
          </select>
        </label>
        <button class="ghost-action" type="button" :disabled="pagination.page + 1 >= pagination.totalPages" @click="nextPage">下一页</button>
      </div>
    </template>

    <section v-else class="invoice-info-entry-card">
      <div class="modal-head">
        <div>
          <p class="eyebrow">开票信息</p>
          <h2>{{ formMode === "edit" ? "编辑记录" : "录入记录" }}</h2>
        </div>
        <div class="invoice-info-entry-head-actions">
          <button class="ghost-action" type="button" data-test="invoice-info-entry-pick-order" @click="openOrderLinePicker">
            选择订单
          </button>
          <button class="ghost-action" type="button" @click="closeForm">关闭</button>
        </div>
      </div>

      <form class="invoice-info-form" @submit.prevent="handleSubmit">
        <div class="invoice-info-form-grid">
          <label><span>创建日期</span><input :value="formatDateTime(form.recordDate)" readonly /></label>
          <label class="field-with-action">
            <span>订单号</span>
            <div class="input-action-wrap">
              <input v-model="form.orderNo" data-test="invoice-info-order-no" />
              <button class="inline-select-btn" type="button" data-test="invoice-info-order-line-picker" @click="openOrderLinePicker">选择</button>
            </div>
          </label>
          <label><span>商品ID</span><input v-model="form.productId" /></label>
          <label><span>商品名称 *</span><input v-model="form.productName" /></label>
          <label><span>品牌</span><input v-model="form.brand" /></label>
          <label><span>商品型号</span><input v-model="form.model" /></label>
          <label><span>订单数量</span><input v-model="form.quantity" type="number" step="0.0001" data-test="invoice-info-quantity" @input="recalculateSalesAmounts" /></label>
          <label><span>单位</span><input v-model="form.unit" /></label>
          <label><span>销售未税单价</span><input v-model="form.salesPrice" type="number" step="0.0001" data-test="invoice-info-sales-price" @input="recalculateSalesAmounts" /></label>
          <label><span>销售含税单价</span><input v-model="form.salesPriceTaxInclusive" type="number" step="0.0001" readonly data-test="invoice-info-sales-price-tax-inclusive" /></label>
          <label><span>销售未税总价</span><input v-model="form.salesAmount" type="number" step="0.0001" readonly data-test="invoice-info-sales-amount" /></label>
          <label><span>销售含税总价</span><input v-model="form.salesAmountTaxInclusive" type="number" step="0.0001" readonly data-test="invoice-info-sales-amount-tax-inclusive" /></label>
          <label><span>税率</span><input :value="FIXED_TAX_RATE_LABEL" readonly /></label>
          <label><span>开票日</span><input v-model="form.invoiceDate" type="date" /></label>
        </div>

        <p v-if="formError" class="form-error">{{ formError }}</p>
        <div class="form-actions">
          <button class="ghost-action" type="button" @click="closeForm">取消</button>
          <button class="primary-action" type="submit" :disabled="formSubmitting">
            {{ formSubmitting ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </section>

    <div v-if="orderLinePickerVisible" class="modal-backdrop" @click.self="closeOrderLinePicker">
      <div class="modal-card wide-modal invoice-info-order-line-modal">
        <div class="modal-head">
          <div>
            <p class="eyebrow">订单行台账</p>
            <h2>选择订单信息</h2>
          </div>
        </div>

        <form class="order-line-picker-filters" @submit.prevent="searchOrderLinePicker">
          <label>
            <span>订单号</span>
            <input v-model="orderLinePickerFilters.orderNo" placeholder="输入订单号" />
          </label>
          <label>
            <span>商品ID</span>
            <input v-model="orderLinePickerFilters.productId" placeholder="输入商品ID" />
          </label>
          <button class="primary-action" type="submit">查询</button>
        </form>

        <div class="table-wrap invoice-info-order-line-table-wrap">
          <table class="invoice-info-order-line-table">
            <thead>
              <tr>
                <th>选择</th>
                <th>订单号</th>
                <th>客户</th>
                <th>商品ID</th>
                <th>商品名称</th>
                <th>品牌</th>
                <th>商品型号</th>
                <th>订单数量</th>
                <th>单位</th>
                <th>销售未税单价</th>
                <th>销售含税单价</th>
                <th>销售未税总价</th>
                <th>销售含税总价</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="orderLineOptionsLoading">
                <td colspan="13" class="empty-row">正在加载订单行…</td>
              </tr>
              <tr v-else-if="!orderLineOptions.length">
                <td colspan="13" class="empty-row">暂无订单行数据</td>
              </tr>
              <tr
                v-for="line in orderLineOptions"
                v-else
                :key="line.id"
                :class="{ selected: String(line.id) === String(orderLinePickerSelectedId) }"
                @click="selectOrderLineRow(line)"
              >
                <td><input v-model="orderLinePickerSelectedId" type="radio" :value="String(line.id)" /></td>
                <td>{{ formatOrderLineOrderNo(line) }}</td>
                <td>{{ line.customerName }}</td>
                <td>{{ line.productId }}</td>
                <td>{{ line.productName }}</td>
                <td>{{ line.brand }}</td>
                <td>{{ line.model }}</td>
                <td>{{ formatNumber(line.quantity) }}</td>
                <td>{{ line.unit }}</td>
                <td>{{ formatNumber(line.salesPrice) }}</td>
                <td>{{ formatNumber(line.salesPriceInTax) }}</td>
                <td>{{ formatNumber(line.salesAmount) }}</td>
                <td>{{ formatNumber(line.salesAmountInTax) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="orderLinePickerPagination.totalElements > 0" class="invoice-info-pagination">
          <button
            class="ghost-action"
            type="button"
            :disabled="orderLinePickerPagination.page <= 0 || orderLineOptionsLoading"
            @click="goToOrderLinePickerPage(orderLinePickerPagination.page - 1)"
          >
            上一页
          </button>
          <span>第 {{ orderLinePickerPagination.page + 1 }} / {{ Math.max(orderLinePickerPagination.totalPages, 1) }} 页（共 {{ orderLinePickerPagination.totalElements }} 条）</span>
          <button
            class="ghost-action"
            type="button"
            :disabled="orderLinePickerPagination.page + 1 >= orderLinePickerPagination.totalPages || orderLineOptionsLoading"
            @click="goToOrderLinePickerPage(orderLinePickerPagination.page + 1)"
          >
            下一页
          </button>
        </div>

        <div class="form-actions">
          <button class="ghost-action" type="button" @click="closeOrderLinePicker">取消</button>
          <button class="primary-action" type="button" :disabled="!orderLinePickerSelected" @click="confirmOrderLinePicker">确认</button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.invoice-info-page {
  display: grid;
  gap: 16px;
}

.invoice-info-toolbar {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: end;
}

.invoice-info-toolbar label {
  display: grid;
  gap: 6px;
  min-width: 180px;
  color: var(--jy-text-primary);
  font-size: 13px;
  font-weight: 700;
}

.invoice-info-toolbar input,
.invoice-info-toolbar select,
.invoice-info-form input,
.invoice-info-form select,
.invoice-info-form textarea,
.order-line-picker-filters input,
.invoice-info-pagination select {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: var(--jy-input-radius);
  background: #fff;
  color: var(--jy-text-primary);
  font: inherit;
}

.invoice-info-advanced-trigger {
  white-space: nowrap;
}

.invoice-info-advanced-panel {
  position: absolute;
  z-index: 20;
  top: calc(100% + 8px);
  left: 0;
  width: min(720px, 100%);
  padding: 14px;
  border: 1px solid rgba(22, 51, 47, 0.1);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 18px 50px rgba(22, 51, 47, 0.16);
}

.invoice-info-advanced-head,
.invoice-info-advanced-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.invoice-info-advanced-body {
  display: grid;
  gap: 8px;
  margin: 12px 0;
}

.invoice-info-advanced-condition {
  display: grid;
  grid-template-columns: minmax(150px, 210px) minmax(180px, 1fr) auto;
  gap: 8px;
  align-items: center;
}

.invoice-info-advanced-condition select,
.invoice-info-advanced-condition input,
.invoice-info-advanced-date-range {
  width: 100%;
  height: 38px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: var(--jy-input-radius);
  background: #fff;
  color: var(--jy-text-primary);
  font: inherit;
  box-sizing: border-box;
}

.invoice-info-advanced-condition select,
.invoice-info-advanced-condition input {
  padding: 0 12px;
}

.invoice-info-advanced-date-range {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  gap: 6px;
  align-items: center;
  padding: 0 8px;
}

.invoice-info-advanced-date-range input {
  height: 30px;
  padding: 0 4px;
  border: 0;
}

.invoice-info-advanced-date-range span {
  color: var(--jy-text-muted, #7a8985);
  font-size: 13px;
}

.invoice-info-advanced-remove {
  min-width: 64px;
}

.invoice-info-icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: 1px solid rgba(22, 51, 47, 0.1);
  border-radius: 50%;
  background: #fff;
  color: var(--jy-text-primary);
  cursor: pointer;
}

.invoice-info-advanced-empty {
  margin: 0;
  color: var(--jy-text-muted, #7a8985);
  font-size: 13px;
}

.hidden-file-input {
  display: none;
}

.import-error-list {
  margin: 0;
  padding-left: 18px;
  color: #b45309;
  font-size: 13px;
}

.invoice-info-table-wrap {
  border-radius: 8px;
}

.invoice-info-table {
  min-width: 2200px;
  font-size: 12px;
}

.invoice-info-table th,
.invoice-info-table td {
  white-space: nowrap;
}

.invoice-info-order-link {
  border: 0;
  padding: 0;
  background: transparent;
  color: #1d6f9f;
  cursor: pointer;
  font: inherit;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.invoice-info-order-link:hover {
  color: #124f72;
}

.invoice-info-pagination {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.invoice-info-pagination label {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  min-width: max-content;
  white-space: nowrap;
}

.invoice-info-entry-card {
  display: grid;
  gap: 14px;
  padding: 18px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 18px 45px rgba(33, 42, 38, 0.08);
}

.invoice-info-entry-head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  justify-content: flex-end;
}

.invoice-info-form {
  display: grid;
  gap: 14px;
}

.invoice-info-form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.invoice-info-form-grid label {
  display: grid;
  gap: 6px;
  color: var(--jy-text-primary);
  font-size: 13px;
  font-weight: 700;
}

.field-with-action .input-action-wrap {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: stretch;
}

.input-action-wrap input {
  border-top-right-radius: 0;
  border-bottom-right-radius: 0;
}

.inline-select-btn {
  padding: 0 14px;
  border: 1px solid var(--jy-accent);
  border-left: 0;
  border-radius: 0 var(--jy-input-radius) var(--jy-input-radius) 0;
  background: var(--jy-accent);
  color: var(--jy-accent-text);
  cursor: pointer;
  font: inherit;
  white-space: nowrap;
}

.order-line-picker-filters {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr)) auto;
  gap: 10px;
  align-items: end;
  margin-bottom: 14px;
  padding: 12px 14px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.94), rgba(247, 250, 246, 0.78));
}

.order-line-picker-filters label {
  display: grid;
  gap: 6px;
  color: var(--jy-text-primary);
  font-size: 13px;
  font-weight: 700;
}

.invoice-info-order-line-table {
  min-width: 1400px;
  font-size: 12px;
}

.invoice-info-order-line-table tr.selected {
  background: #fff6e8;
}

.invoice-info-order-line-modal .form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 14px;
}

.span-3 {
  grid-column: span 3;
}

@media (max-width: 820px) {
  .invoice-info-form-grid,
  .order-line-picker-filters {
    grid-template-columns: 1fr;
  }

  .span-3 {
    grid-column: span 1;
  }
}
</style>

