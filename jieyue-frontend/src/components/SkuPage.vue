<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from "vue";
import {
  createSku,
  deleteSkus,
  downloadSkuTemplate,
  fetchSkus,
  importSkus,
  updateSku,
} from "../api/skus";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import {
  commissionTagLabel,
  formatCommissionRateInput,
  formatCommissionRateLabel,
  isValidCommissionRatePercentInput,
  parseCommissionRatePercent,
} from "../lib/commissionRate";
import { showConfirm } from "../lib/confirm";

const skus = ref([]);
const loading = ref(false);
const pageError = ref("");
const formError = ref("");
const formVisible = ref(false);
const editingId = ref(null);
const submitting = ref(false);
const selectedSkuIds = ref([]);
const importMessage = ref("");
const importErrors = ref([]);
const importErrorsVisible = ref(false);
const importErrorsAllVisible = ref(false);
const importedAt = ref("");
const importFileRef = ref(null);
const importing = ref(false);
const cellDetail = ref(null);
const CELL_DETAIL_MIN_LENGTH = 12;
const IMPORT_ERROR_PREVIEW_LENGTH = 12;
const MAX_IMPORT_ERROR_ROWS = 5;
const SKU_COLUMN_WIDTHS_KEY = "jieyue_sku_column_widths";

const SKU_COLUMN_DEFS = [
  { key: "select", width: 64, min: 64, max: 64, resizable: false },
  { key: "customerPartNo", width: 140, min: 80, max: 420, resizable: true },
  { key: "productId", width: 120, min: 80, max: 320, resizable: true },
  { key: "customerDescription", width: 180, min: 100, max: 480, resizable: true },
  { key: "productName", width: 140, min: 90, max: 360, resizable: true },
  { key: "model", width: 180, min: 100, max: 480, resizable: true },
  { key: "brand", width: 100, min: 70, max: 240, resizable: true },
  { key: "unit", width: 72, min: 56, max: 160, resizable: true },
  { key: "commission", width: 400, min: 200, max: 880, resizable: true },
  { key: "salesCount", width: 90, min: 72, max: 140, resizable: true },
  { key: "salesUntaxedTotal", width: 120, min: 96, max: 200, resizable: true },
  { key: "operationTime", width: 150, min: 120, max: 220, resizable: true },
  { key: "actions", width: 88, min: 72, max: 120, resizable: false },
];

function loadColumnWidths() {
  const defaults = Object.fromEntries(SKU_COLUMN_DEFS.map((col) => [col.key, col.width]));
  if (typeof sessionStorage === "undefined") {
    return defaults;
  }
  try {
    const saved = JSON.parse(sessionStorage.getItem(SKU_COLUMN_WIDTHS_KEY) || "{}");
    return SKU_COLUMN_DEFS.reduce((acc, col) => {
      const savedWidth = Number(saved[col.key]);
      acc[col.key] = Number.isFinite(savedWidth)
        ? Math.min(col.max, Math.max(col.min, savedWidth))
        : col.width;
      if (col.key === "commission" && Number.isFinite(savedWidth) && savedWidth <= 220) {
        acc[col.key] = col.width;
      }
      return acc;
    }, {});
  } catch {
    return defaults;
  }
}

const columnWidths = reactive(loadColumnWidths());
const resizing = ref(null);

function columnDef(key) {
  return SKU_COLUMN_DEFS.find((col) => col.key === key);
}

function columnStyle(key) {
  const width = columnWidths[key];
  return {
    width: `${width}px`,
    minWidth: `${width}px`,
    maxWidth: `${width}px`,
  };
}

function persistColumnWidths() {
  if (typeof sessionStorage !== "undefined") {
    sessionStorage.setItem(SKU_COLUMN_WIDTHS_KEY, JSON.stringify({ ...columnWidths }));
  }
}

function onColumnResizeMove(event) {
  if (!resizing.value) {
    return;
  }
  const def = columnDef(resizing.value.key);
  if (!def) {
    return;
  }
  const delta = event.clientX - resizing.value.startX;
  columnWidths[resizing.value.key] = Math.min(
    def.max,
    Math.max(def.min, resizing.value.startWidth + delta),
  );
}

function stopColumnResize() {
  if (!resizing.value) {
    return;
  }
  resizing.value = null;
  document.removeEventListener("mousemove", onColumnResizeMove);
  document.removeEventListener("mouseup", stopColumnResize);
  document.body.style.cursor = "";
  document.body.style.userSelect = "";
  persistColumnWidths();
}

function startColumnResize(key, event) {
  const def = columnDef(key);
  if (!def?.resizable) {
    return;
  }
  resizing.value = {
    key,
    startX: event.clientX,
    startWidth: columnWidths[key],
  };
  document.addEventListener("mousemove", onColumnResizeMove);
  document.addEventListener("mouseup", stopColumnResize);
  document.body.style.cursor = "col-resize";
  document.body.style.userSelect = "none";
}
const MAX_COMMISSION_RATES = 10;

const filters = reactive({
  productId: "",
  partNo: "",
  productName: "",
  model: "",
  brand: "",
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const emptyForm = () => ({
  customerPartNo: "",
  productId: "",
  customerDescription: "",
  productName: "",
  model: "",
  brand: "",
  unit: "",
  salesCount: 0,
  salesUntaxedTotal: null,
  commissionRates: [],
});

const form = reactive(emptyForm());

const showListSection = computed(() => !formVisible.value);
const displayedImportErrors = computed(() => importErrors.value.slice(0, MAX_IMPORT_ERROR_ROWS));
const hasMoreImportErrors = computed(() => importErrors.value.length > MAX_IMPORT_ERROR_ROWS);
const hiddenImportErrorCount = computed(() => Math.max(0, importErrors.value.length - MAX_IMPORT_ERROR_ROWS));
const visibleSkuIds = computed(() => skus.value.map((sku) => sku.id));
const selectedVisibleSkuIds = computed(() => (
  selectedSkuIds.value.filter((id) => visibleSkuIds.value.includes(id))
));
const allVisibleSkusSelected = computed(() => (
  visibleSkuIds.value.length > 0
  && visibleSkuIds.value.every((id) => selectedSkuIds.value.includes(id))
));

function commissionTagText(item) {
  return commissionTagLabel(item);
}

function addCommissionRate() {
  if (form.commissionRates.length >= MAX_COMMISSION_RATES) {
    return;
  }
  form.commissionRates.push({ beneficiary: "", rate: "" });
}

function removeCommissionRate(index) {
  form.commissionRates.splice(index, 1);
}

function normalizedCommissionRatesFromSku(sku) {
  if (Array.isArray(sku.commissionRates) && sku.commissionRates.length) {
    return sku.commissionRates.slice(0, MAX_COMMISSION_RATES).map((rate) => ({
      beneficiary: rate.beneficiary || "",
      rate: formatCommissionRateInput(rate.rate),
    }));
  }
  return [];
}

function resetForm() {
  Object.assign(form, emptyForm());
  editingId.value = null;
  formError.value = "";
}

function openCreateForm() {
  resetForm();
  formVisible.value = true;
}

function openEditForm(sku) {
  editingId.value = sku.id;
  form.customerPartNo = sku.customerPartNo || "";
  form.productId = sku.productId || "";
  form.customerDescription = sku.customerDescription || "";
  form.productName = sku.productName;
  form.model = sku.model || "";
  form.brand = sku.brand || "";
  form.unit = sku.unit || "";
  form.salesCount = sku.salesCount ?? 0;
  form.salesUntaxedTotal = sku.salesUntaxedTotal ?? null;
  form.commissionRates = normalizedCommissionRatesFromSku(sku);
  formError.value = "";
  formVisible.value = true;
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

function displayValue(value) {
  return value == null || value === "" ? "—" : value;
}

function formatDateTime(value) {
  if (!value) {
    return "—";
  }
  return String(value).replace("T", " ").slice(0, 19);
}

function truncatePreview(value, maxLength = IMPORT_ERROR_PREVIEW_LENGTH) {
  const text = displayValue(value);
  if (text === "—" || String(text).length <= maxLength) {
    return text;
  }
  return `${String(text).slice(0, maxLength)}...`;
}

function shouldOpenImportErrorDetail(value) {
  const text = displayValue(value);
  return text !== "—" && String(text).length > IMPORT_ERROR_PREVIEW_LENGTH;
}

function dismissImportErrors() {
  importErrorsVisible.value = false;
  importErrorsAllVisible.value = false;
  importErrors.value = [];
  importedAt.value = "";
}

function openAllImportErrors() {
  importErrorsAllVisible.value = true;
}

function closeAllImportErrors() {
  importErrorsAllVisible.value = false;
}

function commissionSummary(sku) {
  if (!sku.commissionRates?.length) {
    return "—";
  }
  return sku.commissionRates.map((rate) => commissionTagText(rate)).join("；");
}

function shouldOpenCellDetail(value) {
  const text = displayValue(value);
  return text !== "—" && text.length > CELL_DETAIL_MIN_LENGTH;
}

function openCellDetail(label, value) {
  const text = displayValue(value);
  if (text === "—") {
    return;
  }
  cellDetail.value = { label, value: text };
}

function closeCellDetail() {
  cellDetail.value = null;
}

function syncSelectedSkuIds() {
  const visibleIds = new Set(visibleSkuIds.value);
  selectedSkuIds.value = selectedSkuIds.value.filter((id) => visibleIds.has(id));
}

function isSkuSelected(id) {
  return selectedSkuIds.value.includes(id);
}

function setSkuSelected(id, selected) {
  if (selected) {
    if (!selectedSkuIds.value.includes(id)) {
      selectedSkuIds.value = [...selectedSkuIds.value, id];
    }
    return;
  }
  selectedSkuIds.value = selectedSkuIds.value.filter((item) => item !== id);
}

function setAllVisibleSkusSelected(selected) {
  if (!selected) {
    const visibleIds = new Set(visibleSkuIds.value);
    selectedSkuIds.value = selectedSkuIds.value.filter((id) => !visibleIds.has(id));
    return;
  }
  selectedSkuIds.value = Array.from(new Set([
    ...selectedSkuIds.value,
    ...visibleSkuIds.value,
  ]));
}

async function loadSkus() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchSkus({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    skus.value = result.content;
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
    syncSelectedSkuIds();
  } catch (error) {
    pageError.value = error.message || "加载SKU列表失败";
    skus.value = [];
    selectedSkuIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadSkus();
}

async function goToPage(page) {
  pagination.page = page;
  await loadSkus();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadSkus();
}

async function handleSubmit() {
  if (!form.productName.trim()) {
    formError.value = "商品名称为必填项";
    return;
  }

  for (const rate of form.commissionRates) {
    if (!isValidCommissionRatePercentInput(rate.rate)) {
      formError.value = "提成比例请输入 0 到 100 之间的数字，最多两位小数";
      return;
    }
  }

  submitting.value = true;
  formError.value = "";

  const payload = {
    customerPartNo: form.customerPartNo.trim() || null,
    productId: form.productId.trim() || null,
    customerDescription: form.customerDescription.trim() || null,
    productName: form.productName.trim(),
    model: form.model.trim() || null,
    brand: form.brand.trim() || null,
    unit: form.unit.trim() || null,
    commissionRates: form.commissionRates
      .slice(0, MAX_COMMISSION_RATES)
      .map((rate, index) => ({
        beneficiary: rate.beneficiary.trim(),
        rate: parseCommissionRatePercent(rate.rate),
        sortOrder: index + 1,
      }))
      .filter((rate) => rate.beneficiary || rate.rate != null),
  };

  try {
    if (editingId.value) {
      await updateSku(editingId.value, payload);
    } else {
      await createSku(payload);
    }
    closeForm();
    await loadSkus();
  } catch (error) {
    formError.value = error.message || "保存SKU失败";
  } finally {
    submitting.value = false;
  }
}

function triggerImport() {
  importFileRef.value?.click();
}

async function handleImportFile(event) {
  const file = event.target.files?.[0];
  event.target.value = "";
  if (!file) {
    return;
  }

  importMessage.value = "";
  importErrors.value = [];
  importErrorsVisible.value = false;
  importErrorsAllVisible.value = false;
  importedAt.value = "";
  importing.value = true;
  try {
    const result = await importSkus(file);
    importMessage.value = `导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`;
    importErrors.value = Array.isArray(result.errors) ? result.errors : [];
    importedAt.value = result.createdAt || "";
    importErrorsVisible.value = importErrors.value.length > 0;
    await loadSkus();
  } catch (error) {
    importMessage.value = error.message || "导入SKU失败";
  } finally {
    importing.value = false;
  }
}
async function handleDownloadTemplate() {
  try {
    await downloadSkuTemplate();
  } catch (error) {
    importMessage.value = error.message || "下载模板失败";
  }
}

async function handleDeleteSelected() {
  const ids = selectedVisibleSkuIds.value;
  if (!ids.length) {
    importMessage.value = "请先选择要删除的SKU";
    return;
  }
  if (!(await showConfirm(`是否确认删除 ${ids.length} 条记录？`))) {
    return;
  }
  try {
    await deleteSkus(ids);
    importMessage.value = `已删除 ${ids.length} 条SKU`;
    selectedSkuIds.value = [];
    await loadSkus();
  } catch (error) {
    importMessage.value = error.message || "删除SKU失败";
  }
}

onMounted(loadSkus);

onUnmounted(() => {
  document.removeEventListener("mousemove", onColumnResizeMove);
  document.removeEventListener("mouseup", stopColumnResize);
});
</script>

<template>
  <section class="panel" data-test="sku-page">
    <div class="panel-head">
      <div>
        <h2>SKU资料</h2>
        <p>维护客户料号、商品信息、销售提成人员及销售统计数据。</p>
      </div>
      <div class="actions-row">
        <template v-if="!formVisible">
          <button
            class="primary-action"
            data-test="sku-create-button"
            type="button"
            @click="openCreateForm"
          >
            新增SKU
          </button>
          <button class="ghost-action" data-test="sku-download-template" type="button" @click="handleDownloadTemplate">
            下载模板
          </button>
          <button
            class="ghost-action"
            data-test="sku-import-button"
            type="button"
            :disabled="importing"
            @click="triggerImport"
          >
            {{ importing ? "导入中…" : "导入SKU" }}
          </button>
          <button
            class="ghost-action danger-action"
            data-test="sku-delete-selected"
            type="button"
            :disabled="selectedVisibleSkuIds.length === 0"
            @click="handleDeleteSelected"
          >
            删除选中({{ selectedVisibleSkuIds.length }})
          </button>
          <input
            ref="importFileRef"
            class="hidden-file-input"
            data-test="sku-import-file"
            type="file"
            accept=".xlsx,.xls"
            @change="handleImportFile"
          />
        </template>
      </div>
    </div>

    <div v-if="formVisible" class="customer-form-card">
      <div class="panel-head compact-head">
        <h3>{{ editingId ? "编辑SKU" : "新增SKU" }}</h3>
        <button class="ghost-action" type="button" @click="closeForm">取消</button>
      </div>

      <form class="customer-form sku-form" data-test="sku-form" @submit.prevent="handleSubmit">
        <div class="sku-form-row sku-form-row-3 span-2" data-test="sku-form-main-row">
          <label>
            客户料号Code
            <input v-model="form.customerPartNo" data-test="sku-form-part-no" placeholder="客户料号Code" />
          </label>
          <label>
            商品ID
            <input v-model="form.productId" data-test="sku-form-product-id" placeholder="商品ID" />
          </label>
          <label>
            商品名称
            <input v-model="form.productName" data-test="sku-form-name" placeholder="商品名称" required />
          </label>
        </div>
        <label class="span-2" data-test="sku-form-description-row">
          客户描述
          <input v-model="form.customerDescription" data-test="sku-form-customer-description" placeholder="客户描述" />
        </label>
        <div class="sku-form-row sku-form-row-3 span-2" data-test="sku-form-spec-row">
          <label>
            商品型号
            <input v-model="form.model" data-test="sku-form-model" placeholder="商品型号" />
          </label>
          <label>
            品牌
            <input v-model="form.brand" data-test="sku-form-brand" placeholder="品牌" />
          </label>
          <label>
            单位
            <input v-model="form.unit" data-test="sku-form-unit" placeholder="单位" />
          </label>
        </div>
        <div class="span-2 commission-rate-section">
          <div class="commission-rate-head">
            <h4>销售提成人员</h4>
            <button
              class="ghost-action"
              data-test="sku-commission-add"
              type="button"
              :disabled="form.commissionRates.length >= MAX_COMMISSION_RATES"
              @click="addCommissionRate"
            >
              新增
            </button>
          </div>
          <div class="commission-rate-list">
            <div
              v-for="(rate, index) in form.commissionRates"
              :key="index"
              class="commission-rate-row"
            >
              <input
                v-model="rate.beneficiary"
                :data-test="`sku-commission-beneficiary-${index}`"
                placeholder="销售姓名"
              />
              <input
                v-model="rate.rate"
                :data-test="`sku-commission-rate-${index}`"
                type="text"
                inputmode="decimal"
                placeholder="比例%，如 1.25"
              />
              <button
                class="ghost-action"
                :data-test="`sku-commission-remove-${index}`"
                type="button"
                @click="removeCommissionRate(index)"
              >
                删除
              </button>
            </div>
            <p v-if="form.commissionRates.length === 0" class="panel-hint">暂无提成人员</p>
          </div>
        </div>
        <div class="span-2 sku-stat-section" data-test="sku-form-stats">
          <div class="sku-stat-divider"></div>
          <div class="sku-form-row sku-form-row-2">
            <div class="sku-readonly-field">
              <span>销售次数</span>
              <strong data-test="sku-form-sales-count-value">{{ form.salesCount ?? 0 }}</strong>
            </div>
            <div class="sku-readonly-field">
              <span>销售未税总价</span>
              <strong data-test="sku-form-sales-untaxed-total-value">{{ displayValue(form.salesUntaxedTotal) }}</strong>
            </div>
          </div>
        </div>
        <p v-if="formError" class="form-error span-2" role="alert">{{ formError }}</p>

        <div class="form-actions span-2">
          <button class="primary-action" data-test="sku-form-submit" type="submit" :disabled="submitting">
            {{ submitting ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </div>

    <template v-else>
      <form class="filters compact" @submit.prevent="handleSearch">
        <label>
          商品ID
          <input v-model="filters.productId" data-test="sku-search-product-id" placeholder="商品ID" />
        </label>
        <label>
          客户料号Code
          <input v-model="filters.partNo" data-test="sku-search-part-no" placeholder="客户料号Code" />
        </label>
        <label>
          商品名称
          <input v-model="filters.productName" data-test="sku-search-product-name" placeholder="商品名称" />
        </label>
        <label>
          商品型号
          <input v-model="filters.model" data-test="sku-search-model" placeholder="商品型号" />
        </label>
        <label>
          品牌
          <input v-model="filters.brand" data-test="sku-search-brand" placeholder="品牌" />
        </label>
        <button class="primary-action" data-test="sku-search-submit" type="submit">查询</button>
      </form>

      <p v-if="importMessage" class="page-hint" data-test="sku-import-message">{{ importMessage }}</p>
      <div
        v-if="importErrorsVisible && importErrors.length"
        class="import-errors-panel"
        data-test="sku-import-errors"
      >
        <div class="import-errors-head">
          <h3>SKU导入错误明细</h3>
          <button
            class="primary-action"
            data-test="sku-import-errors-confirm"
            type="button"
            @click="dismissImportErrors"
          >
            确认
          </button>
        </div>
        <div class="table-wrap import-errors-wrap">
          <table class="import-errors-table">
            <thead>
              <tr>
                <th>导入时间</th>
                <th>行号</th>
                <th>字段</th>
                  <th>原始值</th>
                <th>错误原因</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(error, index) in displayedImportErrors"
                :key="`${error.rowNum}-${error.field}-${index}`"
              >
                <td>{{ formatDateTime(importedAt) }}</td>
                <td>{{ error.rowNum }}</td>
                <td>{{ error.field || "—" }}</td>
                <td>
                  <button
                    v-if="shouldOpenImportErrorDetail(error.rawValue)"
                    type="button"
                    class="sku-cell-text"
                    :data-test="`sku-import-error-raw-${index}`"
                    @click="openCellDetail('原始值', error.rawValue)"
                  >
                    {{ truncatePreview(error.rawValue) }}
                  </button>
                  <span v-else>{{ truncatePreview(error.rawValue) }}</span>
                </td>
                <td>
                  <button
                    v-if="shouldOpenImportErrorDetail(error.message)"
                    type="button"
                    class="sku-cell-text import-error-message"
                    :data-test="`sku-import-error-message-${index}`"
                    @click="openCellDetail('错误原因', error.message)"
                  >
                    {{ truncatePreview(error.message) }}
                  </button>
                  <span v-else class="import-error-message">{{ truncatePreview(error.message) }}</span>
                </td>
              </tr>
            </tbody>
          </table>
          <button
            v-if="hasMoreImportErrors"
            class="import-errors-more"
            data-test="sku-import-errors-more"
            type="button"
            @click="openAllImportErrors"
          >
            ...更多（还有 {{ hiddenImportErrorCount }} 条）
          </button>
        </div>
      </div>
      <p v-if="pageError" class="page-error" role="alert">{{ pageError }}</p>
      <p v-else-if="loading" class="page-hint">正在加载SKU资料…</p>

      <div class="table-wrap sku-table-wrap">
        <table class="sku-table" data-test="sku-table">
          <colgroup>
            <col v-for="col in SKU_COLUMN_DEFS" :key="col.key" :style="columnStyle(col.key)" />
          </colgroup>
          <thead>
            <tr>
              <th class="select-column sku-resizable-th" :style="columnStyle('select')">
                <span class="select-heading">选择</span>
                <input
                  data-test="sku-select-all"
                  type="checkbox"
                  :checked="allVisibleSkusSelected"
                  :disabled="skus.length === 0"
                  @change="setAllVisibleSkusSelected($event.target.checked)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('customerPartNo')">
                <span class="sku-th-label">客户料号Code</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-customerPartNo"
                  @mousedown.prevent="startColumnResize('customerPartNo', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('productId')">
                <span class="sku-th-label">商品ID</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-productId"
                  @mousedown.prevent="startColumnResize('productId', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('customerDescription')">
                <span class="sku-th-label">客户描述</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-customerDescription"
                  @mousedown.prevent="startColumnResize('customerDescription', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('productName')">
                <span class="sku-th-label">商品名称</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-productName"
                  @mousedown.prevent="startColumnResize('productName', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('model')">
                <span class="sku-th-label">商品型号</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-model"
                  @mousedown.prevent="startColumnResize('model', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('brand')">
                <span class="sku-th-label">品牌</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-brand"
                  @mousedown.prevent="startColumnResize('brand', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('unit')">
                <span class="sku-th-label">单位</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-unit"
                  @mousedown.prevent="startColumnResize('unit', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('commission')">
                <span class="sku-th-label">销售提成人员</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-commission"
                  @mousedown.prevent="startColumnResize('commission', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('salesCount')">
                <span class="sku-th-label">销售次数</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-salesCount"
                  @mousedown.prevent="startColumnResize('salesCount', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('salesUntaxedTotal')">
                <span class="sku-th-label">销售未税总价</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-salesUntaxedTotal"
                  @mousedown.prevent="startColumnResize('salesUntaxedTotal', $event)"
                />
              </th>
              <th class="sku-resizable-th" :style="columnStyle('operationTime')">
                <span class="sku-th-label">操作时间</span>
                <span
                  class="sku-col-resizer"
                  data-test="sku-col-resizer-operationTime"
                  @mousedown.prevent="startColumnResize('operationTime', $event)"
                />
              </th>
              <th class="sku-action-column" :style="columnStyle('actions')">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!loading && skus.length === 0">
              <td colspan="13" class="empty-row">暂无SKU资料</td>
            </tr>
            <tr v-for="sku in skus" :key="sku.id">
              <td class="select-column" :style="columnStyle('select')">
                <input
                  :data-test="`sku-select-${sku.id}`"
                  type="checkbox"
                  :checked="isSkuSelected(sku.id)"
                  @change="setSkuSelected(sku.id, $event.target.checked)"
                />
              </td>
              <td class="sku-text-cell" :style="columnStyle('customerPartNo')">
                <button
                  v-if="shouldOpenCellDetail(sku.customerPartNo)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-part-no-${sku.id}`"
                  @click="openCellDetail('客户料号Code', sku.customerPartNo)"
                >
                  {{ displayValue(sku.customerPartNo) }}
                </button>
                <span v-else class="sku-cell-plain">{{ displayValue(sku.customerPartNo) }}</span>
              </td>
              <td class="sku-text-cell" :style="columnStyle('productId')">
                <button
                  v-if="shouldOpenCellDetail(sku.productId)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-product-id-${sku.id}`"
                  @click="openCellDetail('商品ID', sku.productId)"
                >
                  {{ displayValue(sku.productId) }}
                </button>
                <span v-else class="sku-cell-plain">{{ displayValue(sku.productId) }}</span>
              </td>
              <td class="sku-text-cell" :style="columnStyle('customerDescription')">
                <button
                  v-if="shouldOpenCellDetail(sku.customerDescription)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-customer-description-${sku.id}`"
                  @click="openCellDetail('客户描述', sku.customerDescription)"
                >
                  {{ displayValue(sku.customerDescription) }}
                </button>
                <span v-else class="sku-cell-plain">{{ displayValue(sku.customerDescription) }}</span>
              </td>
              <td class="sku-text-cell" :style="columnStyle('productName')">
                <button
                  v-if="shouldOpenCellDetail(sku.productName)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-product-name-${sku.id}`"
                  @click="openCellDetail('商品名称', sku.productName)"
                >
                  {{ sku.productName }}
                </button>
                <span v-else class="sku-cell-plain">{{ sku.productName }}</span>
              </td>
              <td class="sku-text-cell" :style="columnStyle('model')">
                <button
                  v-if="shouldOpenCellDetail(sku.model)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-model-${sku.id}`"
                  @click="openCellDetail('商品型号', sku.model)"
                >
                  {{ displayValue(sku.model) }}
                </button>
                <span v-else class="sku-cell-plain">{{ displayValue(sku.model) }}</span>
              </td>
              <td class="sku-text-cell" :style="columnStyle('brand')">
                <button
                  v-if="shouldOpenCellDetail(sku.brand)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-brand-${sku.id}`"
                  @click="openCellDetail('品牌', sku.brand)"
                >
                  {{ displayValue(sku.brand) }}
                </button>
                <span v-else class="sku-cell-plain">{{ displayValue(sku.brand) }}</span>
              </td>
              <td class="sku-text-cell" :style="columnStyle('unit')">
                <button
                  v-if="shouldOpenCellDetail(sku.unit)"
                  type="button"
                  class="sku-cell-text"
                  :data-test="`sku-cell-unit-${sku.id}`"
                  @click="openCellDetail('单位', sku.unit)"
                >
                  {{ displayValue(sku.unit) }}
                </button>
                <span v-else class="sku-cell-plain">{{ displayValue(sku.unit) }}</span>
              </td>
              <td class="sku-commission-cell" :style="columnStyle('commission')">
                <button
                  v-if="shouldOpenCellDetail(commissionSummary(sku))"
                  type="button"
                  class="sku-cell-text sku-commission-trigger"
                  :data-test="`sku-cell-commission-${sku.id}`"
                  @click="openCellDetail('销售提成人员', commissionSummary(sku))"
                >
                  <span class="commission-tags commission-tags-table">
                    <span
                      v-for="(rate, rateIndex) in sku.commissionRates"
                      :key="`${sku.id}-commission-${rateIndex}`"
                      class="commission-tag-item"
                      :data-test="`sku-commission-tag-${sku.id}-${rateIndex}`"
                    >
                      <span class="commission-tag-name">{{ rate.beneficiary || "未命名" }}</span>
                      <span class="commission-tag-rate">{{ formatCommissionRateLabel(rate.rate) }}</span>
                    </span>
                  </span>
                </button>
                <span v-else-if="sku.commissionRates?.length" class="commission-tags commission-tags-table">
                  <span
                    v-for="(rate, rateIndex) in sku.commissionRates"
                    :key="`${sku.id}-commission-plain-${rateIndex}`"
                    class="commission-tag-item"
                  >
                    <span class="commission-tag-name">{{ rate.beneficiary || "未命名" }}</span>
                    <span class="commission-tag-rate">{{ formatCommissionRateLabel(rate.rate) }}</span>
                  </span>
                </span>
                <span v-else class="sku-cell-plain">—</span>
              </td>
              <td class="sku-number-cell" :style="columnStyle('salesCount')">{{ sku.salesCount ?? 0 }}</td>
              <td class="sku-number-cell" :style="columnStyle('salesUntaxedTotal')">{{ displayValue(sku.salesUntaxedTotal) }}</td>
              <td class="sku-datetime-cell" :style="columnStyle('operationTime')">{{ formatDateTime(sku.operationTime) }}</td>
              <td class="sku-action-column" :style="columnStyle('actions')">
                <button
                  class="ghost-action table-action"
                  :data-test="`sku-edit-${sku.id}`"
                  type="button"
                  @click="openEditForm(sku)"
                >
                  编辑
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="!loading && pagination.totalElements > 0" class="pagination" data-test="sku-pagination">
        <button
          class="ghost-action"
          data-test="sku-prev-page"
          type="button"
          :disabled="pagination.page <= 0"
          @click="goToPage(pagination.page - 1)"
        >
          上一页
        </button>
        <span data-test="sku-page-info">
          第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）
        </span>
        <label class="pagination-size">
          每页
          <select
            data-test="sku-page-size"
            :value="pagination.size"
            @change="changePageSize(Number($event.target.value))"
          >
            <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
          </select>
        </label>
        <button
          class="ghost-action"
          data-test="sku-next-page"
          type="button"
          :disabled="pagination.page >= pagination.totalPages - 1"
          @click="goToPage(pagination.page + 1)"
        >
          下一页
        </button>
      </div>

      <div
        v-if="cellDetail"
        class="modal-backdrop"
        data-test="sku-cell-detail-modal"
        @click.self="closeCellDetail"
      >
        <div class="modal-card sku-cell-detail-modal">
          <div class="panel-head compact-head">
            <h3>{{ cellDetail.label }}</h3>
            <button class="ghost-action" data-test="sku-cell-detail-close" type="button" @click="closeCellDetail">
              关闭
            </button>
          </div>
          <p class="sku-cell-detail-content" data-test="sku-cell-detail-content">{{ cellDetail.value }}</p>
        </div>
      </div>

      <div
        v-if="importErrorsAllVisible"
        class="modal-backdrop"
        data-test="sku-import-errors-all-modal"
        @click.self="closeAllImportErrors"
      >
        <div class="modal-card import-errors-modal">
          <div class="panel-head compact-head">
            <h3>SKU导入错误明细（共 {{ importErrors.length }} 条）</h3>
            <button
              class="ghost-action"
              data-test="sku-import-errors-all-close"
              type="button"
              @click="closeAllImportErrors"
            >
              关闭
            </button>
          </div>
          <div class="table-wrap import-errors-wrap">
            <table class="import-errors-table">
              <thead>
                <tr>
                  <th>导入时间</th>
                  <th>行号</th>
                  <th>字段</th>
                  <th>原始值</th>
                  <th>错误原因</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(error, index) in importErrors"
                  :key="`all-${error.rowNum}-${error.field}-${index}`"
                >
                  <td>{{ formatDateTime(importedAt) }}</td>
                  <td>{{ error.rowNum }}</td>
                  <td>{{ error.field || "—" }}</td>
                  <td>
                    <button
                      v-if="shouldOpenImportErrorDetail(error.rawValue)"
                      type="button"
                      class="sku-cell-text"
                    @click="openCellDetail('原始值', error.rawValue)"
                    >
                      {{ truncatePreview(error.rawValue) }}
                    </button>
                    <span v-else>{{ truncatePreview(error.rawValue) }}</span>
                  </td>
                  <td>
                    <button
                      v-if="shouldOpenImportErrorDetail(error.message)"
                      type="button"
                      class="sku-cell-text import-error-message"
                      @click="openCellDetail('错误原因', error.message)"
                    >
                      {{ truncatePreview(error.message) }}
                    </button>
                    <span v-else class="import-error-message">{{ truncatePreview(error.message) }}</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </template>
  </section>
</template>

<style scoped>
.sku-form-row {
  display: grid;
  gap: 14px;
}

.sku-form-row-3 {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.sku-form-row-2 {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.select-column {
  width: 64px;
  text-align: center;
}

.select-heading {
  display: block;
  margin-bottom: 4px;
  font-size: 12px;
  color: #5c667a;
}

.danger-action {
  border-color: #fecaca;
  color: #b91c1c;
}

.ghost-action:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.inline-hint {
  color: #8a5a00;
  font-size: 13px;
  white-space: nowrap;
}

.commission-rate-head {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 10px;
  margin-bottom: 10px;
}

.commission-rate-head h4 {
  margin: 0;
  font-size: 14px;
}

.commission-rate-list {
  display: grid;
  gap: 10px;
}

.commission-rate-row {
  display: grid;
  grid-template-columns: minmax(140px, 220px) minmax(90px, 120px) auto;
  gap: 8px;
  align-items: center;
}

.commission-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.commission-tag {
  display: inline-flex;
  align-items: center;
  min-height: 22px;
  padding: 2px 8px;
  border: 1px solid rgba(88, 154, 219, 0.24);
  border-radius: 999px;
  background: #eaf5ff;
  color: #22619b;
  font-size: 12px;
  line-height: 1.3;
  white-space: nowrap;
}

.sku-stat-section {
  display: grid;
  gap: 14px;
}

.sku-stat-divider {
  height: 1px;
  background: #d7dee8;
}

.sku-readonly-field {
  display: grid;
  gap: 8px;
  color: #5c667a;
  font-size: 13px;
}

.sku-readonly-field strong {
  min-height: 40px;
  display: flex;
  align-items: center;
  padding: 9px 11px;
  border: 1px solid #d9e2ef;
  border-radius: 8px;
  background: #f7f9fc;
  color: #1f2937;
  font-size: 14px;
  font-weight: 600;
}

.import-errors-panel {
  margin-bottom: 16px;
}

.import-errors-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.import-errors-head h3 {
  margin: 0;
  font-size: 16px;
  color: #1e4a72;
}

.import-errors-wrap {
  margin-top: 0;
}

.import-errors-more {
  display: block;
  width: 100%;
  margin-top: 8px;
  padding: 8px 0 0;
  border: none;
  background: none;
  color: #22619b;
  font-size: 14px;
  text-align: center;
  cursor: pointer;
}

.import-errors-more:hover {
  color: #1e4a72;
}

.import-errors-modal {
  width: min(920px, calc(100vw - 32px));
  max-height: min(80vh, 720px);
  overflow: auto;
}

.import-errors-table td:last-child,
.import-error-message {
  color: #b42318;
}

.sku-datetime-cell {
  white-space: nowrap;
}

.sku-table-wrap {
  overflow: auto;
}

.sku-table {
  table-layout: fixed;
  width: max-content;
  min-width: 100%;
}

.sku-resizable-th {
  position: relative;
  padding-right: 10px;
  overflow: hidden;
}

.sku-th-label {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sku-col-resizer {
  position: absolute;
  top: 0;
  right: 0;
  width: 8px;
  height: 100%;
  cursor: col-resize;
  user-select: none;
}

.sku-col-resizer:hover,
.sku-col-resizer:active {
  background: rgba(34, 97, 155, 0.18);
}

.sku-action-column {
  text-align: center;
}

.sku-number-cell {
  white-space: nowrap;
  text-align: right;
}

.sku-cell-text,
.sku-cell-plain {
  display: block;
  width: 100%;
  max-width: 100%;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sku-cell-text {
  padding: 0;
  border: none;
  background: none;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.sku-cell-text:hover {
  color: #22619b;
}

.sku-commission-cell {
  overflow: visible;
  vertical-align: top;
}

.sku-commission-trigger {
  width: 100%;
  white-space: normal;
  overflow: visible;
  text-overflow: unset;
  text-align: left;
  line-height: 1.5;
}

.commission-tags-table {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 6px;
  max-width: 100%;
}

.commission-tag-item {
  display: inline-flex;
  align-items: center;
  flex: 0 0 auto;
  gap: 4px;
  min-height: 24px;
  padding: 2px 8px;
  border: 1px solid rgba(88, 154, 219, 0.28);
  border-radius: 999px;
  background: #f4f9ff;
  white-space: nowrap;
  max-width: none;
}

.commission-tag-name {
  font-weight: 600;
  color: #1e4a72;
  white-space: nowrap;
}

.commission-tag-rate {
  padding-left: 6px;
  border-left: 1px solid rgba(34, 97, 155, 0.18);
  color: #0f766e;
  font-size: 12px;
  font-weight: 600;
}

.sku-cell-detail-modal {
  width: min(640px, calc(100vw - 32px));
}

.sku-cell-detail-content {
  margin: 0;
  padding: 4px 2px 8px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
  color: #1f2937;
}

@media (max-width: 720px) {
  .sku-form-row-3,
  .sku-form-row-2,
  .commission-rate-row {
    grid-template-columns: 1fr;
  }
}
</style>
