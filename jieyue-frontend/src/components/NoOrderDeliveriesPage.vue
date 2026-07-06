<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { fetchCustomerOptions } from "../api/customers";
import {
  createNoOrderDelivery,
  deleteNoOrderDeliveries,
  fetchNoOrderDeliveries,
  getNoOrderDelivery,
  printNoOrderDeliveryNote,
  updateNoOrderDelivery,
} from "../api/noOrderDeliveries";
import { fetchSalesGroupInfos } from "../api/salesGroupInfos";
import { fetchSkus, matchSku } from "../api/skus";
import { fetchSupplierOptions } from "../api/suppliers";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { showConfirm } from "../lib/confirm";
import { calculateOrderAmounts, formatAmountPreview } from "../lib/pricing";
import { parsePeopleBlock } from "../lib/salesGroupInfoFormat";

const props = defineProps({
  currentUser: {
    type: Object,
    default: null,
  },
});

const records = ref([]);
const customers = ref([]);
const suppliers = ref([]);
const salesGroupInfos = ref([]);
const selectedIds = ref([]);
const loading = ref(false);
const pageError = ref("");

const formVisible = ref(false);
const formMode = ref("create");
const formError = ref("");
const formSubmitting = ref(false);
const editingId = ref(null);
const activeTab = ref("basic");

const skuOptions = ref([]);
const skuOptionsLoading = ref(false);
const skuPickerVisible = ref(false);
const skuPickerSelectedId = ref("");
const skuPickerFilters = reactive({
  customerPartNo: "",
  productId: "",
  productName: "",
});
const skuPickerPagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const filters = reactive({
  customerId: "",
  productId: "",
  status: "",
});

const emptyForm = () => ({
  deliveryDate: new Date().toISOString().slice(0, 10),
  salesGroup: "",
  customerId: "",
  customerOrderDept: "",
  customerOrderContact: "",
  customerPurchaser: "",
  customerPartNo: "",
  productId: "",
  customerDescription: "",
  productName: "",
  model: "",
  brand: "",
  quantity: "",
  unit: "",
  salesPrice: "",
  assignee: "",
  status: "",
  costPrice: "",
  attachmentNote: "",
  supplierId: "",
  supplierContact: "",
  supplierContactInfo: "",
  remarks: "",
});

const form = reactive(emptyForm());

const statusOptions = [
  { value: "", label: "全部" },
  { value: "有订单", label: "有订单" },
  { value: "无订单", label: "无订单" },
];

const formStatusOptions = statusOptions.filter((option) => option.value);
const pageSizeOptions = PAGE_SIZE_OPTIONS;

const entryTabs = [
  { id: "basic", label: "基础信息" },
  { id: "customer", label: "客户资料" },
  { id: "sku", label: "SKU资料" },
  { id: "supplier", label: "供应商资料" },
];

const visibleIds = computed(() => records.value.map((record) => record.id));
const isAllVisibleSelected = computed(() => (
  visibleIds.value.length > 0 && visibleIds.value.every((id) => selectedIds.value.includes(id))
));

const salesGroupOptions = computed(() => salesGroupInfos.value
  .map((item) => item.companyShortName)
  .filter(Boolean));

const userSalesGroup = computed(() => props.currentUser?.salesGroup || "");
const isAdminUser = computed(() => props.currentUser?.role === "ADMIN");
const availableSalesGroupOptions = computed(() => {
  if (!isAdminUser.value) {
    return userSalesGroup.value ? [userSalesGroup.value] : [];
  }
  if (form.salesGroup && !salesGroupOptions.value.includes(form.salesGroup)) {
    return [form.salesGroup, ...salesGroupOptions.value];
  }
  return salesGroupOptions.value;
});

function getGroupLeadersForShortName(shortName) {
  if (!shortName) {
    return [];
  }
  const info = salesGroupInfos.value.find((item) => item.companyShortName === shortName);
  if (!info?.groupLeader) {
    return [];
  }
  return parsePeopleBlock(info.groupLeader);
}

function mergeAssigneeOptions(leaders, currentAssignee) {
  const options = [...leaders];
  const current = currentAssignee?.trim();
  if (current && !options.includes(current)) {
    options.unshift(current);
  }
  return options;
}

const assigneeOptions = computed(() =>
  mergeAssigneeOptions(getGroupLeadersForShortName(form.salesGroup), form.assignee),
);

const calculatedAmounts = computed(() => calculateOrderAmounts({
  quantity: form.quantity,
  salesPrice: form.salesPrice,
  costPrice: form.costPrice,
}));

const skuPickerSelectedSku = computed(() =>
  skuOptions.value.find((sku) => String(sku.id) === String(skuPickerSelectedId.value)) || null,
);

const showListSection = computed(() => !formVisible.value);

function resetForm() {
  Object.assign(form, emptyForm());
  formError.value = "";
  editingId.value = null;
  formMode.value = "create";
  activeTab.value = "basic";
}

function openCreateForm() {
  resetForm();
  if (!isAdminUser.value) {
    form.salesGroup = userSalesGroup.value;
    handleSalesGroupChange();
  }
  formVisible.value = true;
}

async function openEditForm(id) {
  resetForm();
  formMode.value = "edit";
  editingId.value = id;
  try {
    const record = await getNoOrderDelivery(id);
    Object.assign(form, {
      deliveryDate: record.deliveryDate || "",
      salesGroup: record.salesGroup || "",
      customerId: record.customerId ? String(record.customerId) : "",
      customerOrderDept: record.customerOrderDept || "",
      customerOrderContact: record.customerOrderContact || "",
      customerPurchaser: record.customerPurchaser || "",
      customerPartNo: record.customerPartNo || "",
      productId: record.productId || "",
      customerDescription: record.customerDescription || "",
      productName: record.productName || "",
      model: record.model || "",
      brand: record.brand || "",
      quantity: record.quantity ?? "",
      unit: record.unit || "",
      salesPrice: record.salesPrice ?? "",
      assignee: record.assignee || "",
      status: record.status || "",
      costPrice: record.costPrice ?? "",
      attachmentNote: record.attachmentNote || "",
      supplierId: record.supplierId ? String(record.supplierId) : "",
      supplierContact: record.supplierContact || "",
      supplierContactInfo: record.supplierContactInfo || "",
      remarks: record.remarks || "",
    });
    formVisible.value = true;
  } catch (error) {
    pageError.value = error.message || "加载详情失败";
  }
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

function selectedCustomer() {
  return customers.value.find((customer) => String(customer.id) === String(form.customerId));
}

function selectedSupplier() {
  return suppliers.value.find((supplier) => String(supplier.id) === String(form.supplierId));
}

function handleCustomerChange() {
  const customer = selectedCustomer();
  if (!customer) {
    form.customerOrderDept = "";
    form.customerOrderContact = "";
    form.customerPurchaser = "";
    return;
  }
  form.customerOrderDept = customer.department || "";
  form.customerOrderContact = customer.orderer || "";
  form.customerPurchaser = customer.procurementContact || "";
}

function handleSupplierChange() {
  const supplier = selectedSupplier();
  if (!supplier) {
    form.supplierContact = "";
    form.supplierContactInfo = "";
    return;
  }
  form.supplierContact = supplier.contactPerson || "";
  form.supplierContactInfo = supplier.contactInfo || "";
}

function handleSalesGroupChange() {
  const leaders = getGroupLeadersForShortName(form.salesGroup);
  if (form.assignee && !leaders.includes(form.assignee)) {
    form.assignee = leaders.length === 1 ? leaders[0] : "";
  } else if (!form.assignee && leaders.length === 1) {
    form.assignee = leaders[0];
  }
}

function clearSkuFields() {
  form.customerPartNo = "";
  form.productId = "";
  form.customerDescription = "";
  form.productName = "";
  form.model = "";
  form.brand = "";
  form.unit = "";
}

function applySkuToForm(sku) {
  if (!sku) {
    return;
  }
  form.customerPartNo = sku.customerPartNo || "";
  form.productId = sku.productId || "";
  form.customerDescription = sku.customerDescription || "";
  form.productName = sku.productName || "";
  form.model = sku.model || "";
  form.brand = sku.brand || "";
  form.unit = sku.unit || "";
}

async function loadSkuOptions() {
  skuOptionsLoading.value = true;
  try {
    const result = await fetchSkus({
      partNo: skuPickerFilters.customerPartNo,
      productId: skuPickerFilters.productId,
      productName: skuPickerFilters.productName,
      page: skuPickerPagination.page,
      size: skuPickerPagination.size,
    });
    skuOptions.value = result.content || [];
    skuPickerPagination.page = result.page ?? 0;
    skuPickerPagination.size = result.size ?? DEFAULT_PAGE_SIZE;
    skuPickerPagination.totalPages = result.totalPages ?? 0;
    skuPickerPagination.totalElements = result.totalElements ?? 0;
    if (!skuOptions.value.some((sku) => String(sku.id) === String(skuPickerSelectedId.value))) {
      skuPickerSelectedId.value = "";
    }
  } catch (error) {
    skuOptions.value = [];
    skuPickerPagination.totalPages = 0;
    skuPickerPagination.totalElements = 0;
    formError.value = error.message || "加载SKU资料失败";
  } finally {
    skuOptionsLoading.value = false;
  }
}

async function openSkuPicker() {
  skuPickerFilters.customerPartNo = "";
  skuPickerFilters.productId = "";
  skuPickerFilters.productName = "";
  skuPickerPagination.page = 0;
  skuPickerSelectedId.value = "";
  skuPickerVisible.value = true;
  await loadSkuOptions();
}

function closeSkuPicker() {
  skuPickerVisible.value = false;
  skuPickerSelectedId.value = "";
}

function selectSkuRow(sku) {
  skuPickerSelectedId.value = String(sku.id);
}

function confirmSkuPicker() {
  if (!skuPickerSelectedSku.value) {
    return;
  }
  applySkuToForm(skuPickerSelectedSku.value);
  closeSkuPicker();
}

function searchSkuPicker() {
  skuPickerPagination.page = 0;
  skuPickerSelectedId.value = "";
  loadSkuOptions();
}

function goToSkuPickerPage(page) {
  skuPickerPagination.page = page;
  loadSkuOptions();
}

async function matchSkuByCurrentFields() {
  const customerPartNo = form.customerPartNo.trim();
  const productId = form.productId.trim();
  if (!customerPartNo && !productId) {
    clearSkuFields();
    return;
  }
  try {
    const result = await matchSku({ customerPartNo, productId });
    if (result?.sku) {
      applySkuToForm(result.sku);
    }
  } catch {
    // 手工录入允许保存；匹配失败时不阻断。
  }
}

function payloadFromForm() {
  return {
    deliveryDate: form.deliveryDate || null,
    salesGroup: form.salesGroup.trim(),
    customerId: form.customerId ? Number(form.customerId) : null,
    customerOrderDept: form.customerOrderDept.trim(),
    customerOrderContact: form.customerOrderContact.trim(),
    customerPurchaser: form.customerPurchaser.trim(),
    customerPartNo: form.customerPartNo.trim(),
    productId: form.productId.trim(),
    customerDescription: form.customerDescription.trim(),
    productName: form.productName.trim(),
    model: form.model.trim(),
    brand: form.brand.trim(),
    quantity: form.quantity ? Number(form.quantity) : null,
    unit: form.unit.trim(),
    salesPrice: form.salesPrice ? Number(form.salesPrice) : null,
    assignee: form.assignee.trim(),
    status: form.status.trim(),
    costPrice: form.costPrice ? Number(form.costPrice) : null,
    attachmentNote: form.attachmentNote.trim(),
    supplierId: form.supplierId ? Number(form.supplierId) : null,
    supplierContact: form.supplierContact.trim(),
    supplierContactInfo: form.supplierContactInfo.trim(),
    remarks: form.remarks.trim(),
  };
}

function validateForm() {
  if (!form.deliveryDate) {
    activeTab.value = "basic";
    return "送货日期不能为空";
  }
  if (!form.salesGroup.trim()) {
    activeTab.value = "basic";
    return "采购组不能为空";
  }
  if (!form.productName.trim()) {
    activeTab.value = "sku";
    return "商品名称不能为空";
  }
  if (!form.quantity || Number(form.quantity) <= 0) {
    activeTab.value = "basic";
    return "数量必须大于0";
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
      await updateNoOrderDelivery(editingId.value, payload);
    } else {
      await createNoOrderDelivery(payload);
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
    const result = await fetchNoOrderDeliveries({
      page: pagination.page,
      size: pagination.size,
      customerId: filters.customerId,
      productId: filters.productId,
      status: filters.status,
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

async function loadOptions() {
  const [customerResult, supplierResult, salesGroupResult] = await Promise.all([
    fetchCustomerOptions(),
    fetchSupplierOptions(),
    fetchSalesGroupInfos({ page: 0, size: 200 }),
  ]);
  customers.value = customerResult;
  suppliers.value = supplierResult;
  salesGroupInfos.value = salesGroupResult.content || [];
}

function handleSearch() {
  pagination.page = 0;
  loadRecords();
}

function resetSearch() {
  filters.customerId = "";
  filters.productId = "";
  filters.status = "";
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

async function handleDelete() {
  if (!selectedIds.value.length) {
    pageError.value = "请选择要删除的数据";
    return;
  }
  const confirmed = await showConfirm({
    title: "删除无订单送货记录",
    message: `确定删除选中的 ${selectedIds.value.length} 条记录吗？`,
    confirmText: "删除",
  });
  if (!confirmed) {
    return;
  }
  try {
    await deleteNoOrderDeliveries(selectedIds.value);
    selectedIds.value = [];
    await loadRecords();
  } catch (error) {
    pageError.value = error.message || "删除失败";
  }
}

async function handlePrintDeliveryNote() {
  pageError.value = "";
  try {
    await printNoOrderDeliveryNote({
      customerId: filters.customerId,
      productId: filters.productId,
      status: filters.status,
      ids: selectedIds.value,
    });
  } catch (error) {
    pageError.value = error.message || "打印送货单失败";
  }
}

function formatNumber(value) {
  if (value == null || value === "") {
    return "";
  }
  return Number(value).toLocaleString("zh-CN", { maximumFractionDigits: 2 });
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
  try {
    await loadOptions();
  } catch {
    customers.value = [];
    suppliers.value = [];
    salesGroupInfos.value = [];
  }
  await loadRecords();
});
</script>

<template>
  <section class="panel no-order-page" data-test="no-order-deliveries-page">
    <template v-if="showListSection">
    <form class="no-order-toolbar" @submit.prevent="handleSearch">
      <label>
        <span>客户</span>
        <select v-model="filters.customerId">
          <option value="">全部</option>
          <option v-for="customer in customers" :key="customer.id" :value="customer.id">
            {{ customer.customerName }}
          </option>
        </select>
      </label>
      <label>
        <span>商品ID</span>
        <input v-model="filters.productId" placeholder="输入商品ID" />
      </label>
      <label>
        <span>现况</span>
        <select v-model="filters.status">
          <option v-for="option in statusOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>
      </label>
      <button class="primary-action" type="submit">查询</button>
      <button class="ghost-action" type="button" @click="resetSearch">重置</button>
      <button class="primary-action" type="button" @click="openCreateForm">录入</button>
      <button class="ghost-action" type="button" data-test="no-order-print-delivery-note" @click="handlePrintDeliveryNote">打印送货单</button>
      <button class="ghost-action" type="button" @click="handleDelete">删除</button>
    </form>

    <p v-if="pageError" class="page-error">{{ pageError }}</p>
    <p v-if="loading" class="page-hint">正在加载无订单送货记录…</p>

    <div class="table-wrap no-order-table-wrap">
      <table class="no-order-table">
        <thead>
          <tr>
            <th><input type="checkbox" :checked="isAllVisibleSelected" @change="toggleSelectAll" /></th>
            <th>编号</th>
            <th>送货日期</th>
            <th>采购组</th>
            <th>客户</th>
            <th>客户订购部门</th>
            <th>客户订购人</th>
            <th>客户采购</th>
            <th>客户料号</th>
            <th>商品ID</th>
            <th>客户描述</th>
            <th>商品名称</th>
            <th>商品型号</th>
            <th>品牌</th>
            <th>数量</th>
            <th>单位</th>
            <th>销售未税单价</th>
            <th>销售未税总价</th>
            <th>销售负责人</th>
            <th>现况</th>
            <th>成本未税单价</th>
            <th>成本未税总价</th>
            <th>附件</th>
            <th>供应商</th>
            <th>供应商联系人</th>
            <th>供应商联系方式</th>
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && !records.length">
            <td colspan="28" class="empty-row">暂无无订单送货记录</td>
          </tr>
          <tr v-for="(record, index) in records" :key="record.id">
            <td><input type="checkbox" :checked="selectedIds.includes(record.id)" @change="toggleSelect(record.id)" /></td>
            <td>{{ pagination.page * pagination.size + index + 1 }}</td>
            <td>{{ record.deliveryDate }}</td>
            <td>{{ record.salesGroup }}</td>
            <td>{{ record.customerName }}</td>
            <td>{{ record.customerOrderDept }}</td>
            <td>{{ record.customerOrderContact }}</td>
            <td>{{ record.customerPurchaser }}</td>
            <td>{{ record.customerPartNo }}</td>
            <td>{{ record.productId }}</td>
            <td>{{ record.customerDescription }}</td>
            <td>{{ record.productName }}</td>
            <td>{{ record.model }}</td>
            <td>{{ record.brand }}</td>
            <td>{{ formatNumber(record.quantity) }}</td>
            <td>{{ record.unit }}</td>
            <td>{{ formatNumber(record.salesPrice) }}</td>
            <td>{{ formatNumber(record.salesAmount) }}</td>
            <td>{{ record.assignee }}</td>
            <td>{{ record.status }}</td>
            <td>{{ formatNumber(record.costPrice) }}</td>
            <td>{{ formatNumber(record.costAmount) }}</td>
            <td>{{ record.attachmentNote }}</td>
            <td>{{ record.supplierName }}</td>
            <td>{{ record.supplierContact }}</td>
            <td>{{ record.supplierContactInfo }}</td>
            <td>{{ record.remarks }}</td>
            <td><button class="ghost-action table-action" type="button" @click="openEditForm(record.id)">编辑</button></td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="no-order-pagination">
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

    <section v-if="formVisible" class="no-order-entry-card">
        <div class="modal-head">
          <div>
            <p class="eyebrow">无订单送货记录</p>
            <h2>{{ formMode === "edit" ? "编辑记录" : "录入记录" }}</h2>
          </div>
        </div>

        <div class="entry-tabs" role="tablist" aria-label="无订单送货记录录入页签">
          <button
            v-for="tab in entryTabs"
            :key="tab.id"
            class="entry-tab"
            :class="{ active: activeTab === tab.id }"
            type="button"
            role="tab"
            :aria-selected="activeTab === tab.id"
            @click="activeTab = tab.id"
          >
            {{ tab.label }}
          </button>
        </div>

        <form class="no-order-form" @submit.prevent="handleSubmit">
          <div v-show="activeTab === 'basic'" class="entry-tab-panel entry-section-card">
            <h3 class="entry-section-title">基础信息</h3>
            <div class="no-order-form-grid">
              <label>
                <span>送货日期 *</span>
                <input v-model="form.deliveryDate" type="date" />
              </label>
              <label>
                <span>采购组 *</span>
                <select v-model="form.salesGroup" @change="handleSalesGroupChange">
                  <option value="">请选择采购组</option>
                  <option v-for="group in availableSalesGroupOptions" :key="group" :value="group">{{ group }}</option>
                </select>
              </label>
              <label>
                <span>销售负责人</span>
                <select v-model="form.assignee" :disabled="!form.salesGroup">
                  <option value="">{{ form.salesGroup ? "请选择销售负责人" : "请先选择采购组" }}</option>
                  <option v-for="person in assigneeOptions" :key="person" :value="person">{{ person }}</option>
                </select>
              </label>
              <label>
                <span>现况</span>
                <select v-model="form.status">
                  <option value="">请选择现况</option>
                  <option v-for="option in formStatusOptions" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
              </label>
              <label>
                <span>数量 *</span>
                <input v-model="form.quantity" type="number" min="0" step="0.0001" />
              </label>
              <label>
                <span>销售未税单价</span>
                <input v-model="form.salesPrice" type="number" min="0" step="0.0001" />
              </label>
              <label>
                <span>销售含税单价</span>
                <input :value="formatAmountPreview(calculatedAmounts.salesPriceInTax)" readonly disabled />
              </label>
              <label>
                <span>销售未税总价</span>
                <input :value="formatAmountPreview(calculatedAmounts.salesAmount)" readonly disabled />
              </label>
              <label>
                <span>销售含税总价</span>
                <input :value="formatAmountPreview(calculatedAmounts.salesAmountInTax)" readonly disabled />
              </label>
              <label>
                <span>成本未税单价</span>
                <input v-model="form.costPrice" type="number" min="0" step="0.0001" />
              </label>
              <label>
                <span>成本未税总价</span>
                <input :value="formatAmountPreview(calculatedAmounts.costAmount)" readonly disabled />
              </label>
              <label class="span-3">
                <span>备注</span>
                <textarea v-model="form.remarks" rows="3"></textarea>
              </label>
            </div>
          </div>

          <div v-show="activeTab === 'customer'" class="entry-tab-panel entry-section-card">
            <h3 class="entry-section-title">客户资料</h3>
            <div class="no-order-form-grid">
              <label>
                <span>客户</span>
                <select v-model="form.customerId" @change="handleCustomerChange">
                  <option value="">请选择客户</option>
                  <option v-for="customer in customers" :key="customer.id" :value="customer.id">
                    {{ customer.customerName }}
                  </option>
                </select>
              </label>
              <label>
                <span>客户订购部门</span>
                <input v-model="form.customerOrderDept" />
              </label>
              <label>
                <span>客户订购人</span>
                <input v-model="form.customerOrderContact" />
              </label>
              <label>
                <span>客户采购</span>
                <input v-model="form.customerPurchaser" />
              </label>
            </div>
          </div>

          <div v-show="activeTab === 'sku'" class="entry-tab-panel entry-section-card">
            <h3 class="entry-section-title">SKU资料 *</h3>
            <div class="no-order-form-grid">
              <label class="field-with-action">
                <span>客户料号</span>
                <div class="input-action-wrap">
                  <input v-model="form.customerPartNo" @blur="matchSkuByCurrentFields" />
                  <button class="inline-select-btn" type="button" @click="openSkuPicker">选择</button>
                </div>
              </label>
              <label class="field-with-action">
                <span>商品ID</span>
                <div class="input-action-wrap">
                  <input v-model="form.productId" @blur="matchSkuByCurrentFields" />
                  <button class="inline-select-btn" type="button" @click="openSkuPicker">选择</button>
                </div>
              </label>
              <label>
                <span>单位</span>
                <input v-model="form.unit" />
              </label>
              <label class="span-3">
                <span>客户描述</span>
                <input v-model="form.customerDescription" />
              </label>
              <label>
                <span>商品名称 *</span>
                <input v-model="form.productName" />
              </label>
              <label>
                <span>商品型号</span>
                <input v-model="form.model" />
              </label>
              <label>
                <span>品牌</span>
                <input v-model="form.brand" />
              </label>
            </div>
          </div>

          <div v-show="activeTab === 'supplier'" class="entry-tab-panel entry-section-card">
            <h3 class="entry-section-title">供应商资料</h3>
            <div class="no-order-form-grid">
              <label>
                <span>供应商</span>
                <select v-model="form.supplierId" @change="handleSupplierChange">
                  <option value="">请选择供应商</option>
                  <option v-for="supplier in suppliers" :key="supplier.id" :value="supplier.id">
                    {{ supplier.supplierName }}
                  </option>
                </select>
              </label>
              <label>
                <span>供应商联系人</span>
                <input v-model="form.supplierContact" />
              </label>
              <label>
                <span>供应商联系方式</span>
                <input v-model="form.supplierContactInfo" />
              </label>
              <label class="span-3">
                <span>附件</span>
                <input v-model="form.attachmentNote" />
              </label>
            </div>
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

    <div v-if="skuPickerVisible" class="modal-backdrop" @click.self="closeSkuPicker">
      <div class="modal-card no-order-sku-modal">
        <div class="modal-head">
          <div>
            <p class="eyebrow">SKU资料</p>
            <h2>选择SKU</h2>
          </div>
          <button class="ghost-action" type="button" @click="closeSkuPicker">关闭</button>
        </div>

        <form class="sku-picker-filters" @submit.prevent="searchSkuPicker">
          <label>
            <span>客户料号</span>
            <input v-model="skuPickerFilters.customerPartNo" />
          </label>
          <label>
            <span>商品ID</span>
            <input v-model="skuPickerFilters.productId" />
          </label>
          <label>
            <span>商品名称</span>
            <input v-model="skuPickerFilters.productName" />
          </label>
          <button class="primary-action" type="submit">查询</button>
        </form>

        <div class="table-wrap no-order-sku-table-wrap">
          <table class="no-order-sku-table">
            <thead>
              <tr>
                <th>选择</th>
                <th>客户料号</th>
                <th>商品ID</th>
                <th>商品名称</th>
                <th>商品型号</th>
                <th>品牌</th>
                <th>单位</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="skuOptionsLoading">
                <td colspan="7" class="empty-row">正在加载SKU资料…</td>
              </tr>
              <tr v-else-if="!skuOptions.length">
                <td colspan="7" class="empty-row">暂无SKU资料</td>
              </tr>
              <tr
                v-for="sku in skuOptions"
                v-else
                :key="sku.id"
                :class="{ selected: String(sku.id) === String(skuPickerSelectedId) }"
                @click="selectSkuRow(sku)"
              >
                <td><input v-model="skuPickerSelectedId" type="radio" :value="String(sku.id)" /></td>
                <td>{{ sku.customerPartNo }}</td>
                <td>{{ sku.productId }}</td>
                <td>{{ sku.productName }}</td>
                <td>{{ sku.model }}</td>
                <td>{{ sku.brand }}</td>
                <td>{{ sku.unit }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="no-order-pagination" v-if="skuPickerPagination.totalElements > 0">
          <button
            class="ghost-action"
            type="button"
            :disabled="skuPickerPagination.page <= 0 || skuOptionsLoading"
            @click="goToSkuPickerPage(skuPickerPagination.page - 1)"
          >
            上一页
          </button>
          <span>第 {{ skuPickerPagination.page + 1 }} / {{ Math.max(skuPickerPagination.totalPages, 1) }} 页（共 {{ skuPickerPagination.totalElements }} 条）</span>
          <button
            class="ghost-action"
            type="button"
            :disabled="skuPickerPagination.page >= skuPickerPagination.totalPages - 1 || skuOptionsLoading"
            @click="goToSkuPickerPage(skuPickerPagination.page + 1)"
          >
            下一页
          </button>
        </div>

        <div class="form-actions">
          <button class="ghost-action" type="button" @click="closeSkuPicker">取消</button>
          <button class="primary-action" type="button" :disabled="!skuPickerSelectedSku" @click="confirmSkuPicker">确认</button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.no-order-page {
  display: grid;
  gap: 16px;
}

.no-order-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: end;
}

.no-order-toolbar label,
.no-order-form label,
.sku-picker-filters label {
  display: grid;
  gap: 6px;
  color: var(--jy-text-primary);
  font-size: 13px;
  font-weight: 700;
}

.no-order-toolbar label {
  min-width: 180px;
}

.no-order-toolbar input,
.no-order-toolbar select,
.no-order-form input,
.no-order-form select,
.no-order-form textarea,
.sku-picker-filters input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: var(--jy-input-radius);
  background: #fff;
  color: var(--jy-text-primary);
  font: inherit;
}

.no-order-table-wrap {
  border-radius: 8px;
}

.no-order-table {
  min-width: 2320px;
  font-size: 12px;
}

.no-order-table th,
.no-order-table td,
.no-order-sku-table th,
.no-order-sku-table td {
  white-space: nowrap;
}

.no-order-pagination {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.no-order-pagination label {
  display: inline-flex;
  gap: 8px;
  align-items: center;
}

.no-order-sku-modal {
  width: min(1120px, calc(100vw - 40px));
  max-height: calc(100vh - 48px);
  overflow: auto;
}

.no-order-entry-card {
  display: grid;
  gap: 14px;
  padding: 18px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 18px 45px rgba(33, 42, 38, 0.08);
}

.entry-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 14px 0;
}

.entry-tab {
  padding: 9px 14px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 999px;
  background: #fff;
  color: var(--jy-text-primary);
  cursor: pointer;
}

.entry-tab.active {
  border-color: var(--jy-accent);
  background: var(--jy-accent);
  color: var(--jy-accent-text);
}

.no-order-form {
  display: grid;
  gap: 14px;
}

.entry-section-card {
  padding: 16px;
  border: 1px solid rgba(22, 51, 47, 0.1);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.72);
}

.entry-section-title {
  margin: 0 0 14px;
}

.no-order-form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.span-3 {
  grid-column: span 3;
}

.input-action-wrap {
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
}

.sku-picker-filters {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
  gap: 12px;
  align-items: end;
  margin-bottom: 14px;
}

.no-order-sku-table {
  min-width: 900px;
}

.no-order-sku-table tr.selected {
  background: #fff6e8;
}

@media (max-width: 820px) {
  .no-order-form-grid,
  .sku-picker-filters {
    grid-template-columns: 1fr;
  }

  .span-3 {
    grid-column: span 1;
  }
}
</style>
