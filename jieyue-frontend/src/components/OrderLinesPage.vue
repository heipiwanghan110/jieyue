<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from "vue";
import { fetchCustomerOptions } from "../api/customers";
import {
  createOrderLine,
  deleteAttachment,
  deleteOrderLines,
  downloadAttachment,
  downloadOrderTemplate,
  exportOrderLines,
  fetchAttachments,
  fetchOrderLines,
  getOrderLine,
  importOrders,
  printDeliveryNote,
  updateOrderLine,
  updateOrderStatus,
  uploadAttachment,
} from "../api/orders";
import { fetchSalesGroupInfos } from "../api/salesGroupInfos";
import { fetchSkus, matchSku } from "../api/skus";
import { fetchSupplierOptions } from "../api/suppliers";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { validateDeliveryNoteSalesGroup } from "../lib/deliveryNote";
import { showConfirm } from "../lib/confirm";
import { showAlert } from "../lib/alert";
import { calculateOrderAmounts, formatAmountPreview } from "../lib/pricing";
import { commissionTagLabel, formatCommissionRateLabel } from "../lib/commissionRate";
import { validateOrderLineEntry } from "../lib/orderLineEntryValidation";
import { parsePeopleBlock } from "../lib/salesGroupInfoFormat";
import OrderLinesLinkedFilter from "./OrderLinesLinkedFilter.vue";

const props = defineProps({
  userRole: {
    type: String,
    default: "",
  },
  focusTarget: {
    type: Object,
    default: null,
  },
});

const canDeliverOrders = computed(() => (
  props.userRole === "ADMIN" || props.userRole === "WAREHOUSE"
));

const orderLines = ref([]);
const orderLineStatusSummary = ref(null);
const selectedOrderLineIds = ref([]);
const customers = ref([]);
const suppliers = ref([]);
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
const salesGroupInfos = ref([]);
const loading = ref(false);
const pageError = ref("");
const pendingFocusTarget = ref(null);
const focusedOrderLineId = ref(null);
const importMessage = ref("");
const importErrors = ref([]);
const importErrorsVisible = ref(false);
const importErrorsAllVisible = ref(false);
const importedAt = ref("");
const importFileRef = ref(null);
const importing = ref(false);
const importCellDetail = ref(null);
const IMPORT_ERROR_PREVIEW_LENGTH = 12;
const MAX_IMPORT_ERROR_ROWS = 5;

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const advancedFieldOptions = [
  { value: "orderDate", label: "下单日期", type: "dateRange" },
  { value: "invoiceDate", label: "开票日期", type: "dateRange" },
  { value: "salesGroup", label: "采购组", type: "select" },
  { value: "customerId", label: "客户", type: "select" },
  { value: "customerOrderDept", label: "客户订购部门" },
  { value: "customerOrderContact", label: "客户订购人" },
  { value: "customerPurchaser", label: "客户采购" },
  { value: "poNo1", label: "PO编号1" },
  { value: "poNo2", label: "PO编号2" },
  { value: "poNo3", label: "PO编号3" },
  { value: "customerPartNo", label: "客户料号" },
  { value: "productId", label: "商品ID" },
  { value: "skuCode", label: "SKU编码" },
  { value: "customerDescription", label: "客户描述" },
  { value: "productName", label: "商品名称" },
  { value: "model", label: "商品型号" },
  { value: "brand", label: "品牌" },
  { value: "quantity", label: "订单数量" },
  { value: "unit", label: "单位" },
  { value: "salesPrice", label: "销售未税单价" },
  { value: "salesAmount", label: "销售未税总价" },
  { value: "salesPriceInTax", label: "销售含税单价" },
  { value: "salesAmountInTax", label: "销售含税总价" },
  { value: "assignee", label: "销售负责人" },
  { value: "status", label: "现况", type: "select" },
  { value: "costPrice", label: "成本未税单价" },
  { value: "costAmount", label: "成本未税总价" },
  { value: "costPriceInTax", label: "成本含税单价" },
  { value: "costAmountInTax", label: "成本含税总价" },
  { value: "attachmentNote", label: "附件" },
  { value: "remarks", label: "备注" },
  { value: "supplierId", label: "供应商", type: "select" },
  { value: "supplierContact", label: "供应商联系人" },
  { value: "supplierContactInfo", label: "供应商联系方式" },
  { value: "grossProfitRate", label: "未税毛利润率" },
  { value: "grossProfit", label: "未税毛利润" },
  { value: "grossProfitInTax", label: "含税毛利润" },
  { value: "invoiceAmount", label: "开票金额" },
  { value: "taxRate", label: "税率" },
  { value: "settlementStatus", label: "结算状态", type: "select" },
  { value: "taxAmount", label: "税额" },
  { value: "rentExpense", label: "房租" },
  { value: "salaryExpense", label: "工资薪金" },
  { value: "otherExpense", label: "其他费用" },
  { value: "netProfitExTax", label: "未税净利润" },
  { value: "netProfitInTax", label: "含税净利润" },
  { value: "netProfitRate", label: "净利润率" },
];

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const filters = reactive({
  customerId: "",
  orderNo: "",
  productId: "",
  productName: "",
  model: "",
  brand: "",
  status: "",
  invoiceCompletionStatus: "",
  orderDateFrom: "",
  orderDateTo: "",
  invoiceDateFrom: "",
  invoiceDateTo: "",
});

const linkedFilterRef = ref(null);
const advancedPanelVisible = ref(false);
const advancedConditions = ref([]);

const orderLineSummary = computed(() => {
  const fallback = {
    ordered: orderLines.value.filter((line) => line.status === "ORDERED").length,
    arrived: orderLines.value.filter((line) => line.status === "ARRIVED").length,
    shipped: orderLines.value.filter((line) => line.status === "SHIPPED").length,
  };
  const summary = orderLineStatusSummary.value || fallback;

  return {
    total: pagination.totalElements || orderLines.value.length,
    currentPage: orderLines.value.length,
    ordered: Number(summary.ordered ?? fallback.ordered),
    arrived: Number(summary.arrived ?? fallback.arrived),
    shipped: Number(summary.shipped ?? fallback.shipped),
  };
});

const visibleOrderLineIds = computed(() => orderLines.value.map((line) => line.id));

const selectedVisibleOrderLineIds = computed(() => (
  selectedOrderLineIds.value.filter((id) => visibleOrderLineIds.value.includes(id))
));

const selectedSingleOrderLineId = computed(() => {
  const ids = selectedVisibleOrderLineIds.value;
  return ids.length === 1 ? ids[0] : null;
});

const activeAdvancedConditions = computed(() => (
  advancedConditions.value
    .map((condition) => normalizeAdvancedCondition(condition))
    .filter((condition) => condition.field && condition.value)
));

function getAdvancedFieldOption(field) {
  return advancedFieldOptions.find((option) => option.value === field) || advancedFieldOptions[0];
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
  if (field === "salesGroup") {
    return salesGroupShortNameOptions.value.map((value) => ({ value, label: value }));
  }
  if (field === "customerId") {
    return customers.value.map((customer) => ({
      value: String(customer.id),
      label: customer.customerName || customer.name || String(customer.id),
    }));
  }
  if (field === "supplierId") {
    return suppliers.value.map((supplier) => ({
      value: String(supplier.id),
      label: supplier.supplierName || supplier.name || String(supplier.id),
    }));
  }
  if (field === "status") {
    return statusOptions.filter((option) => option.value);
  }
  if (field === "settlementStatus") {
    return invoiceCompletionOptions.filter((option) => option.value);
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
    { field: advancedFieldOptions[0]?.value || "", value: "", valueFrom: "", valueTo: "" },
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

async function applyAdvancedConditions() {
  advancedPanelVisible.value = false;
  await handleSearch();
}

const displayedImportErrors = computed(() => importErrors.value.slice(0, MAX_IMPORT_ERROR_ROWS));
const hasMoreImportErrors = computed(() => importErrors.value.length > MAX_IMPORT_ERROR_ROWS);
const hiddenImportErrorCount = computed(() => Math.max(0, importErrors.value.length - MAX_IMPORT_ERROR_ROWS));

const isAllVisibleOrderLinesSelected = computed(() => (
  visibleOrderLineIds.value.length > 0
  && visibleOrderLineIds.value.every((id) => selectedOrderLineIds.value.includes(id))
));

const detailVisible = ref(false);
const detailLoading = ref(false);
const detailError = ref("");
const detailLine = ref(null);
const detailAttachments = ref([]);
const detailForm = reactive({
  assignee: "",
  supplierId: "",
  costPrice: "",
  unit: "",
  remarks: "",
});
const detailActiveTab = ref("basic");
const statusUpdate = ref("");
const detailSubmitting = ref(false);
const attachmentFileRef = ref(null);
const listAttachmentFileRef = ref(null);
const attachmentUploading = ref(false);
const listAttachmentsVisible = ref(false);
const listAttachmentsLoading = ref(false);
const listAttachmentsError = ref("");
const listAttachmentGroups = ref([]);
const listAttachmentTableGroups = computed(() => (
  listAttachmentGroups.value.map((group) => {
    const attachments = group.attachments?.length ? group.attachments : [null];
    return {
      lineId: group.lineId,
      poNo1: group.poNo1 ?? "",
      poNo2: group.poNo2 ?? "",
      poNo3: group.poNo3 ?? "",
      rowSpan: attachments.length,
      attachments,
    };
  })
));
const MAX_ATTACHMENT_SIZE = 5 * 1024 * 1024;

const entryVisible = ref(false);
const entrySubmitting = ref(false);
const entryError = ref("");
const entryMessage = ref("");

const emptyEntryForm = () => ({
  customerId: "",
  orderDate: new Date().toISOString().slice(0, 10),
  invoiceDate: "",
  salesGroup: "",
  customerOrderDept: "",
  customerOrderContact: "",
  customerPurchaser: "",
  poNo1: "",
  poNo2: "",
  poNo3: "",
  customerPartNo: "",
  productId: "",
  skuCode: "",
  customerDescription: "",
  productName: "",
  model: "",
  brand: "",
  quantity: "",
  unit: "",
  salesPrice: "",
  costPrice: "",
  assignee: "",
  status: "ORDERED",
  supplierId: "",
  attachmentNote: "",
  remarks: "",
  selectedSkuId: "",
});

const entryForm = reactive(emptyEntryForm());
const entryActiveTab = ref("basic");

const entryCalculatedAmounts = computed(() => calculateOrderAmounts({
  quantity: entryForm.quantity,
  salesPrice: entryForm.salesPrice,
  costPrice: entryForm.costPrice,
}));

const detailCalculatedAmounts = computed(() => {
  if (!detailLine.value) {
    return calculateOrderAmounts({});
  }
  return calculateOrderAmounts({
    quantity: detailLine.value.quantity,
    salesPrice: detailLine.value.salesPrice,
    costPrice: detailForm.costPrice,
  });
});

const entryTabs = [
  { id: "basic", label: "基础信息" },
  { id: "customer", label: "客户资料" },
  { id: "sku", label: "SKU资料" },
  { id: "supplier", label: "供应商资料" },
];

const showListSection = computed(() => !entryVisible.value);

function resetEntryForm() {
  Object.assign(entryForm, emptyEntryForm());
  entryError.value = "";
  entryActiveTab.value = "basic";
}

function openEntryForm() {
  resetEntryForm();
  entryVisible.value = true;
}

function closeEntryForm() {
  entryVisible.value = false;
  resetEntryForm();
}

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

const salesGroupShortNameOptions = computed(() =>
  salesGroupInfos.value.map((item) => item.companyShortName).filter(Boolean),
);

const entryAssigneeOptions = computed(() =>
  mergeAssigneeOptions(getGroupLeadersForShortName(entryForm.salesGroup), entryForm.assignee),
);

const detailAssigneeOptions = computed(() =>
  mergeAssigneeOptions(
    getGroupLeadersForShortName(detailLine.value?.salesGroup),
    detailForm.assignee,
  ),
);

const skuPickerSelectedSku = computed(() =>
  skuOptions.value.find((sku) => String(sku.id) === String(skuPickerSelectedId.value)) || null,
);

function onEntrySalesGroupChange() {
  const leaders = getGroupLeadersForShortName(entryForm.salesGroup);
  if (entryForm.assignee && !leaders.includes(entryForm.assignee)) {
    entryForm.assignee = leaders.length === 1 ? leaders[0] : "";
  } else if (!entryForm.assignee && leaders.length === 1) {
    entryForm.assignee = leaders[0];
  }
}

function onEntryCustomerChange() {
  const customer = customers.value.find((item) => String(item.id) === entryForm.customerId);
  entryForm.customerOrderDept = customer?.department || "";
  entryForm.customerOrderContact = customer?.orderer || "";
  entryForm.customerPurchaser = customer?.procurementContact || "";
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
    skuPickerPagination.page = result.page;
    skuPickerPagination.size = result.size;
    skuPickerPagination.totalPages = result.totalPages;
    skuPickerPagination.totalElements = result.totalElements;
    if (!skuOptions.value.some((sku) => String(sku.id) === String(skuPickerSelectedId.value))) {
      skuPickerSelectedId.value = "";
    }
  } catch {
    skuOptions.value = [];
    skuPickerPagination.totalPages = 0;
    skuPickerPagination.totalElements = 0;
  } finally {
    skuOptionsLoading.value = false;
  }
}

function applySkuToEntryForm(sku) {
  entryForm.selectedSkuId = sku?.id != null ? String(sku.id) : "";
  entryForm.productId = sku.productId || "";
  entryForm.skuCode = sku.productId || "";
  entryForm.productName = sku.productName || "";
  entryForm.model = sku.model || "";
  entryForm.brand = sku.brand || "";
  entryForm.unit = sku.unit || "";
  entryForm.customerPartNo = sku.customerPartNo || "";
  entryForm.customerDescription = sku.customerDescription || "";

  const leaders = getGroupLeadersForShortName(entryForm.salesGroup);
  if (sku.commissionPersonnel && leaders.includes(sku.commissionPersonnel)) {
    entryForm.assignee = sku.commissionPersonnel;
  } else if (!entryForm.assignee && leaders.length === 1) {
    entryForm.assignee = leaders[0];
  }
}

function clearEntrySkuFields() {
  entryForm.selectedSkuId = "";
  entryForm.customerPartNo = "";
  entryForm.productId = "";
  entryForm.skuCode = "";
  entryForm.customerDescription = "";
  entryForm.productName = "";
  entryForm.model = "";
  entryForm.brand = "";
  entryForm.unit = "";
}

async function openSkuPicker() {
  skuPickerFilters.customerPartNo = entryForm.customerPartNo.trim();
  skuPickerFilters.productId = entryForm.productId.trim();
  skuPickerFilters.productName = entryForm.productName.trim();
  skuPickerPagination.page = 0;
  skuPickerSelectedId.value = "";
  await loadSkuOptions();
  skuPickerVisible.value = true;
}

function closeSkuPicker() {
  skuPickerVisible.value = false;
  skuPickerSelectedId.value = "";
}

function chooseSkuInPicker(sku) {
  skuPickerSelectedId.value = String(sku.id);
}

function confirmSkuPicker() {
  if (!skuPickerSelectedSku.value) {
    return;
  }
  applySkuToEntryForm(skuPickerSelectedSku.value);
  closeSkuPicker();
}

async function searchSkuPicker() {
  skuPickerPagination.page = 0;
  skuPickerSelectedId.value = "";
  await loadSkuOptions();
}

async function goToSkuPickerPage(page) {
  skuPickerPagination.page = page;
  await loadSkuOptions();
}

async function matchEntrySku(payload, { silent = false } = {}) {
  if (!payload.productId && !payload.customerPartNo) {
    if (!silent) {
      entryError.value = "请填写商品ID或客户料号后再匹配";
    }
    return;
  }

  if (!silent) {
    entryError.value = "";
  }
  try {
    const result = await matchSku(payload);
    if (!result.matched || !result.sku) {
      if (!silent) {
        entryError.value = result.reason || result.message || "未匹配到商品资料";
      }
      return;
    }
    applySkuToEntryForm(result.sku);
  } catch (error) {
    if (!silent) {
      entryError.value = error.message || "商品资料匹配失败";
    }
  }
}

async function handleMatchSku() {
  await matchEntrySku({
    productId: entryForm.productId.trim(),
    customerPartNo: entryForm.customerPartNo.trim() || entryForm.skuCode.trim(),
  });
}

async function handleSkuPartNoChange() {
  const partNo = entryForm.customerPartNo.trim();
  if (!partNo) {
    clearEntrySkuFields();
    return;
  }
  const sku = skuOptions.value.find((item) => item.customerPartNo === partNo);
  if (sku) {
    applySkuToEntryForm(sku);
    return;
  }
  await matchEntrySku({ productId: "", customerPartNo: partNo }, { silent: true });
}

async function handleSkuProductIdChange() {
  const productId = entryForm.productId.trim();
  if (!productId) {
    clearEntrySkuFields();
    return;
  }
  const sku = skuOptions.value.find((item) => item.productId === productId);
  if (sku) {
    applySkuToEntryForm(sku);
    return;
  }
  await matchEntrySku({ productId, customerPartNo: "" }, { silent: true });
}

async function handleEntrySubmit() {
  const validation = validateOrderLineEntry(entryForm);
  if (!validation.ok) {
    entryError.value = validation.message;
    if (validation.tab) {
      entryActiveTab.value = validation.tab;
    }
    return;
  }

  entrySubmitting.value = true;
  entryError.value = "";

  try {
    await createOrderLine({
      customerId: Number(entryForm.customerId),
      orderDate: entryForm.orderDate,
      invoiceDate: entryForm.invoiceDate || null,
      salesGroup: entryForm.salesGroup.trim(),
      customerOrderDept: entryForm.customerOrderDept.trim(),
      customerOrderContact: entryForm.customerOrderContact.trim(),
      customerPurchaser: entryForm.customerPurchaser.trim(),
      poNo1: entryForm.poNo1.trim(),
      poNo2: entryForm.poNo2.trim(),
      poNo3: entryForm.poNo3.trim(),
      customerPartNo: entryForm.customerPartNo.trim(),
      productId: entryForm.productId.trim(),
      skuCode: entryForm.skuCode.trim(),
      customerDescription: entryForm.customerDescription.trim(),
      productName: entryForm.productName.trim(),
      model: entryForm.model.trim(),
      brand: entryForm.brand.trim(),
      quantity: Number(entryForm.quantity),
      unit: entryForm.unit.trim(),
      salesPrice: entryForm.salesPrice ? Number(entryForm.salesPrice) : null,
      costPrice: entryForm.costPrice ? Number(entryForm.costPrice) : null,
      assignee: entryForm.assignee.trim(),
      status: entryForm.status,
      supplierId: entryForm.supplierId ? Number(entryForm.supplierId) : null,
      attachmentNote: entryForm.attachmentNote.trim(),
      remarks: entryForm.remarks.trim(),
    });
    entryMessage.value = "订单行录入成功";
    closeEntryForm();
    pagination.page = 0;
    await loadOrderLines();
  } catch (error) {
    entryError.value = error.message || "录入失败";
  } finally {
    entrySubmitting.value = false;
  }
}

const statusOptions = [
  { value: "", label: "全部" },
  { value: "ORDERED", label: "已订货" },
  { value: "ARRIVED", label: "已到货" },
  { value: "SHIPPED", label: "已发货" },
  { value: "CUSTOMER_CANCELLED", label: "客户取消" },
];

const invoiceCompletionOptions = [
  { value: "", label: "全部" },
  { value: "未开票", label: "未开票" },
  { value: "未完成", label: "未完成" },
  { value: "已完成", label: "已完成" },
];

const FROZEN_COLUMNS_STORAGE_KEY = "jieyue-order-lines-frozen-columns";

const LEDGER_COLUMN_WIDTHS = {
  serial: 86,
  orderDate: 110,
  invoiceDate: 110,
  invoiceCompletionStatus: 130,
  invoicedSalesAmount: 110,
  invoicedQuantity: 90,
  commissionAmountText: 160,
  salesGroup: 96,
  customerName: 140,
  customerOrderDept: 120,
  customerOrderContact: 110,
  customerPurchaser: 100,
  poNo1: 110,
  poNo2: 90,
  poNo3: 90,
  customerPartNo: 130,
  productId: 108,
  customerDescription: 140,
  productName: 140,
  model: 110,
  brand: 90,
  quantity: 90,
  unit: 70,
  salesPrice: 110,
  salesAmount: 110,
  salesPriceInTax: 110,
  salesAmountInTax: 110,
  assignee: 90,
  statusLabel: 90,
  costPrice: 110,
  costAmount: 110,
  costPriceInTax: 110,
  costAmountInTax: 110,
  attachmentNote: 100,
  supplierName: 120,
  supplierContact: 110,
  supplierContactInfo: 120,
  commissionRates: 180,
  grossProfitRate: 110,
  grossProfit: 100,
  grossProfitInTax: 100,
};

const ledgerColumns = [
  { key: "orderDate", label: "下单日期" },
  { key: "invoiceDate", label: "开票日期" },
  { key: "invoiceCompletionStatus", label: "是否已完成开票" },
  { key: "invoicedSalesAmount", label: "开票金额" },
  { key: "invoicedQuantity", label: "开票数量" },
  { key: "salesGroup", label: "采购组" },
  { key: "customerName", label: "客户" },
  { key: "customerOrderDept", label: "客户订购部门" },
  { key: "customerOrderContact", label: "客户订购人" },
  { key: "customerPurchaser", label: "客户采购" },
  { key: "poNo1", label: "PO编号1" },
  { key: "poNo2", label: "PO编号2" },
  { key: "poNo3", label: "PO编号3" },
  { key: "customerPartNo", label: "客户料号" },
  { key: "productId", label: "商品ID" },
  { key: "customerDescription", label: "客户描述" },
  { key: "productName", label: "商品名称" },
  { key: "model", label: "商品型号" },
  { key: "brand", label: "品牌" },
  { key: "quantity", label: "订单数量" },
  { key: "unit", label: "单位" },
  { key: "salesPrice", label: "销售未税单价" },
  { key: "salesAmount", label: "销售未税总价" },
  { key: "salesPriceInTax", label: "销售含税单价" },
  { key: "salesAmountInTax", label: "销售含税总价" },
  { key: "assignee", label: "销售负责人" },
  { key: "statusLabel", label: "现况" },
  { key: "costPrice", label: "成本未税单价", sensitive: true },
  { key: "costAmount", label: "成本未税总价", sensitive: true },
  { key: "costPriceInTax", label: "成本含税单价", sensitive: true },
  { key: "costAmountInTax", label: "成本含税总价", sensitive: true },
  { key: "attachmentNote", label: "附件" },
  { key: "remarks", label: "备注" },
  { key: "supplierName", label: "供应商" },
  { key: "supplierContact", label: "供应商联系人" },
  { key: "supplierContactInfo", label: "供应商联系方式" },
  { key: "commissionRates", label: "提成人员", sensitive: true, commissionTags: true },
  { key: "commissionAmountText", label: "提成金额", sensitive: true, multiline: true },
  { key: "grossProfitRate", label: "未税毛利润率", sensitive: true, percent: true },
  { key: "grossProfit", label: "未税毛利润", sensitive: true },
  { key: "grossProfitInTax", label: "含税毛利润", sensitive: true },
];

const ledgerLabels = Object.fromEntries(
  ledgerColumns.map((column) => [column.key, column.label]),
);

function colLabel(key) {
  return ledgerLabels[key] ?? key;
}

const freezePanelVisible = ref(false);

function loadFrozenColumnKeys() {
  try {
    const saved = localStorage.getItem(FROZEN_COLUMNS_STORAGE_KEY);
    if (!saved) {
      return [];
    }
    const parsed = JSON.parse(saved);
    if (!Array.isArray(parsed)) {
      return [];
    }
    return ledgerColumns.filter((column) => parsed.includes(column.key)).map((column) => column.key);
  } catch {
    return [];
  }
}

const frozenColumnKeys = ref(loadFrozenColumnKeys());

const tableLedgerColumns = computed(() => visibleLedgerColumns(orderLines.value[0] ?? null));

const activeFrozenColumnOrder = computed(() => {
  const order = ["serial"];
  for (const column of tableLedgerColumns.value) {
    if (frozenColumnKeys.value.includes(column.key)) {
      order.push(column.key);
    }
  }
  return order;
});

function saveFrozenColumnKeys() {
  localStorage.setItem(FROZEN_COLUMNS_STORAGE_KEY, JSON.stringify(frozenColumnKeys.value));
}

function lineSerialNo(index) {
  return pagination.page * pagination.size + index + 1;
}

function columnWidth(key) {
  return LEDGER_COLUMN_WIDTHS[key] ?? 110;
}

function frozenColumnStyle(key) {
  if (!activeFrozenColumnOrder.value.includes(key)) {
    return {};
  }

  let left = 0;
  for (const columnKey of activeFrozenColumnOrder.value) {
    if (columnKey === key) {
      const width = columnWidth(key);
      return {
        left: `${left}px`,
        minWidth: `${width}px`,
        width: `${width}px`,
        maxWidth: `${width}px`,
      };
    }
    left += columnWidth(columnKey);
  }
  return {};
}

function isColumnFrozen(key) {
  return key === "serial" || frozenColumnKeys.value.includes(key);
}

function isLastFrozenColumn(key) {
  const order = activeFrozenColumnOrder.value;
  return order.length > 0 && order[order.length - 1] === key;
}

function frozenCellClass(key) {
  if (!key || !isColumnFrozen(key)) {
    return {};
  }
  return {
    "ledger-col-frozen": true,
    "ledger-col-frozen-last": isLastFrozenColumn(key),
  };
}

function setColumnFrozen(key, frozen) {
  if (key === "serial") {
    return;
  }

  let keys = frozenColumnKeys.value.filter((item) => item !== key);
  if (frozen) {
    keys.push(key);
    keys = ledgerColumns.filter((column) => keys.includes(column.key)).map((column) => column.key);
  }
  frozenColumnKeys.value = keys;
  saveFrozenColumnKeys();
}

function resetFrozenColumns() {
  frozenColumnKeys.value = [];
  saveFrozenColumnKeys();
}

function syncSelectedOrderLineIds() {
  const visibleIds = new Set(visibleOrderLineIds.value);
  selectedOrderLineIds.value = selectedOrderLineIds.value.filter((id) => visibleIds.has(id));
}

function isOrderLineSelected(id) {
  return selectedOrderLineIds.value.includes(id);
}

function setOrderLineSelected(id, selected) {
  if (selected) {
    if (!selectedOrderLineIds.value.includes(id)) {
      selectedOrderLineIds.value = [...selectedOrderLineIds.value, id];
    }
    return;
  }
  selectedOrderLineIds.value = selectedOrderLineIds.value.filter((item) => item !== id);
}

function setAllVisibleOrderLinesSelected(selected) {
  if (!selected) {
    const visibleIds = new Set(visibleOrderLineIds.value);
    selectedOrderLineIds.value = selectedOrderLineIds.value.filter((id) => !visibleIds.has(id));
    return;
  }
  selectedOrderLineIds.value = Array.from(new Set([
    ...selectedOrderLineIds.value,
    ...visibleOrderLineIds.value,
  ]));
}

function visibleLedgerColumns(line) {
  if (line?.showSensitiveFields) {
    return ledgerColumns;
  }
  return ledgerColumns.filter((column) => !column.sensitive);
}

function formatRatePercent(value) {
  const num = Number(value);
  if (Number.isNaN(num)) {
    return String(value);
  }
  return `${(num * 100).toFixed(2)}%`;
}

function formatCommissionRate(rate) {
  return formatCommissionRateLabel(rate);
}

function displayValue(value) {
  return value == null || value === "" ? "-" : value;
}

function formatDateTime(value) {
  if (!value) {
    return "—";
  }
  return String(value).replace("T", " ").slice(0, 19);
}

function truncatePreview(value, maxLength = IMPORT_ERROR_PREVIEW_LENGTH) {
  const text = value == null || value === "" ? "—" : String(value);
  if (text === "—" || text.length <= maxLength) {
    return text;
  }
  return `${text.slice(0, maxLength)}...`;
}

function shouldOpenImportErrorDetail(value) {
  const text = value == null || value === "" ? "—" : String(value);
  return text !== "—" && text.length > IMPORT_ERROR_PREVIEW_LENGTH;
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

function openImportCellDetail(label, value) {
  const text = value == null || value === "" ? "—" : String(value);
  if (text === "—") {
    return;
  }
  importCellDetail.value = { label, value: text };
}

function closeImportCellDetail() {
  importCellDetail.value = null;
}

function commissionTagText(item) {
  return commissionTagLabel(item);
}

function formatLedgerCell(line, column) {
  const value = line[column.key];
  if (value == null || value === "") {
    return "—";
  }
  if (column.key === "statusLabel") {
    return value;
  }
  if (column.percent) {
    return formatRatePercent(value);
  }
  if (column.commissionTags && Array.isArray(value)) {
    return value.length ? value.map(commissionTagText).join("；") : "—";
  }
  return String(value);
}

function statusTagClass(status) {
  const map = {
    ORDERED: "blue",
    ARRIVED: "amber",
    SHIPPED: "green",
    CUSTOMER_CANCELLED: "gray",
  };
  return map[status] || "gray";
}

function formatPo(line) {
  return [line.poNo1, line.poNo2, line.poNo3].filter(Boolean).join("-") || "—";
}

function buildInvoiceOrderNo(line) {
  const po1 = String(line?.poNo1 || "").trim();
  const po2 = String(line?.poNo2 || "").trim();
  return `${po1}${po2}`;
}

async function focusOrderLine(lineId) {
  focusedOrderLineId.value = lineId;
  if (lineId) {
    selectedOrderLineIds.value = [lineId];
  }
  await nextTick();
  const row = document.querySelector(`[data-order-line-id="${lineId}"]`);
  row?.scrollIntoView({ block: "center", behavior: "smooth" });
}

async function applyFocusTarget(target) {
  const orderNo = String(target?.orderNo || "").trim();
  if (!orderNo) {
    return;
  }
  pendingFocusTarget.value = { orderNo };
  focusedOrderLineId.value = null;
  filters.customerId = "";
  filters.orderNo = orderNo;
  filters.productId = "";
  filters.productName = "";
  filters.model = "";
  filters.brand = "";
  filters.status = "";
  filters.invoiceCompletionStatus = "";
  filters.orderDateFrom = "";
  filters.orderDateTo = "";
  filters.invoiceDateFrom = "";
  filters.invoiceDateTo = "";
  linkedFilterRef.value?.setDimension("orderNo");
  pagination.page = 0;
  await loadOrderLines();
}

async function clearFocusTarget() {
  if (!filters.orderNo && !focusedOrderLineId.value && !pendingFocusTarget.value) {
    return;
  }
  pendingFocusTarget.value = null;
  focusedOrderLineId.value = null;
  filters.orderNo = "";
  selectedOrderLineIds.value = [];
  pagination.page = 0;
  await loadOrderLines();
}

async function loadReferenceData() {
  try {
    customers.value = await fetchCustomerOptions();
    suppliers.value = await fetchSupplierOptions();
    const salesGroupResult = await fetchSalesGroupInfos({ page: 0, size: 200 });
    salesGroupInfos.value = salesGroupResult.content;
  } catch {
    customers.value = [];
    suppliers.value = [];
    salesGroupInfos.value = [];
  }
}

async function loadOrderLines() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchOrderLines({
      page: pagination.page,
      size: pagination.size,
      customerId: filters.customerId,
      orderNo: filters.orderNo,
      productId: filters.productId,
      productName: filters.productName,
      model: filters.model,
      brand: filters.brand,
      status: filters.status,
      invoiceCompletionStatus: filters.invoiceCompletionStatus,
      orderDateFrom: filters.orderDateFrom,
      orderDateTo: filters.orderDateTo,
      invoiceDateFrom: filters.invoiceDateFrom,
      invoiceDateTo: filters.invoiceDateTo,
      advancedConditions: activeAdvancedConditions.value,
    });
    orderLines.value = result.content || [];
    orderLineStatusSummary.value = result.statusSummary || null;
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
    syncSelectedOrderLineIds();
    const focusTarget = pendingFocusTarget.value;
    if (focusTarget?.orderNo) {
      const matchedLine = orderLines.value.find((line) => buildInvoiceOrderNo(line) === focusTarget.orderNo);
      pendingFocusTarget.value = null;
      if (matchedLine) {
        await focusOrderLine(matchedLine.id);
      } else {
        pageError.value = `未找到订单号 ${focusTarget.orderNo} 对应的订单行`;
      }
    }
  } catch (error) {
    pageError.value = error.message || "加载订单行失败";
    orderLines.value = [];
    orderLineStatusSummary.value = null;
    selectedOrderLineIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pendingFocusTarget.value = null;
  focusedOrderLineId.value = null;
  pagination.page = 0;
  await loadOrderLines();
}

function resetFilters() {
  filters.customerId = "";
  filters.orderNo = "";
  filters.productId = "";
  filters.productName = "";
  filters.model = "";
  filters.brand = "";
  filters.status = "";
  filters.invoiceCompletionStatus = "";
  filters.orderDateFrom = "";
  filters.orderDateTo = "";
  filters.invoiceDateFrom = "";
  filters.invoiceDateTo = "";
  clearAdvancedConditions();
  advancedPanelVisible.value = false;
  pendingFocusTarget.value = null;
  focusedOrderLineId.value = null;
  pagination.page = 0;
  loadOrderLines();
}

async function goToPage(page) {
  pagination.page = page;
  await loadOrderLines();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadOrderLines();
}

function triggerImport() {
  importFileRef.value?.click();
}

defineExpose({ triggerImport });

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
    const result = await importOrders(file);
    importMessage.value = `导入完成：成功 ${result.successCount} 条，失败 ${result.failCount} 条`;
    importErrors.value = Array.isArray(result.errors) ? result.errors : [];
    importedAt.value = result.createdAt || "";
    importErrorsVisible.value = importErrors.value.length > 0;
    await loadOrderLines();
  } catch (error) {
    const message = error.message || "导入订单失败";
    importMessage.value = message;
    if (!message.includes("未登录") && !message.includes("登录已失效")) {
      importErrors.value = [{
        rowNum: 0,
        field: "",
        rawValue: "",
        message,
      }];
      importErrorsVisible.value = true;
    }
  } finally {
    importing.value = false;
  }
}

async function handleDownloadTemplate() {
  try {
    await downloadOrderTemplate();
  } catch (error) {
    importMessage.value = error.message || "下载模板失败";
  }
}

async function handleExport() {
  try {
    await exportOrderLines({
      customerId: filters.customerId,
      orderNo: filters.orderNo,
      productId: filters.productId,
      productName: filters.productName,
      model: filters.model,
      brand: filters.brand,
      status: filters.status,
      invoiceCompletionStatus: filters.invoiceCompletionStatus,
      orderDateFrom: filters.orderDateFrom,
      orderDateTo: filters.orderDateTo,
      invoiceDateFrom: filters.invoiceDateFrom,
      invoiceDateTo: filters.invoiceDateTo,
      advancedConditions: activeAdvancedConditions.value,
      ids: selectedVisibleOrderLineIds.value,
    });
  } catch (error) {
    importMessage.value = error.message || "导出失败";
  }
}

async function resolveLinesForDeliveryNoteCheck() {
  const selectedIds = selectedVisibleOrderLineIds.value;
  return orderLines.value.filter((line) => selectedIds.includes(line.id));
}

async function handlePrintDeliveryNote() {
  const selectedIds = selectedVisibleOrderLineIds.value;

  try {
    if (selectedIds.length) {
      const lines = await resolveLinesForDeliveryNoteCheck();
      const validation = validateDeliveryNoteSalesGroup(lines);
      if (!validation.ok) {
        await showAlert(validation.message);
        return;
      }
    }

    await printDeliveryNote({
      customerId: filters.customerId,
      orderNo: filters.orderNo,
      productId: filters.productId,
      productName: filters.productName,
      model: filters.model,
      brand: filters.brand,
      status: filters.status,
      invoiceCompletionStatus: filters.invoiceCompletionStatus,
      orderDateFrom: filters.orderDateFrom,
      orderDateTo: filters.orderDateTo,
      invoiceDateFrom: filters.invoiceDateFrom,
      invoiceDateTo: filters.invoiceDateTo,
      advancedConditions: activeAdvancedConditions.value,
      ids: selectedIds,
    });
  } catch (error) {
    await showAlert(error.message || "打印送货单失败");
  }
}

async function handleDeliverSelected() {
  const ids = selectedVisibleOrderLineIds.value;
  if (!ids.length) {
    await showAlert("请先选择要送货的订单行");
    return;
  }

  const eligibleIds = orderLines.value
    .filter((line) => ids.includes(line.id) && line.status === "ARRIVED")
    .map((line) => line.id);
  if (!eligibleIds.length) {
    await showAlert("所选订单行当前状态不允许送货");
    return;
  }

  if (!(await showConfirm("是否确认送货？"))) {
    return;
  }

  try {
    for (const id of eligibleIds) {
      await updateOrderStatus(id, "SHIPPED");
    }
    importMessage.value = `已送货 ${eligibleIds.length} 条订单行`;
    selectedOrderLineIds.value = selectedOrderLineIds.value.filter((id) => !eligibleIds.includes(id));
    await loadOrderLines();
  } catch (error) {
    importMessage.value = error.message || "送货失败";
  }
}

function hasActiveLinkedInvoice(line) {
  const status = line.invoiceCompletionStatus;
  return status && status !== "未开票";
}

async function handleCancelSelected() {
  const ids = selectedVisibleOrderLineIds.value;
  if (!ids.length) {
    await showAlert("请先选择要取消的订单行");
    return;
  }

  const eligibleIds = orderLines.value
    .filter((line) => ids.includes(line.id) && ["ORDERED", "ARRIVED"].includes(line.status) && !hasActiveLinkedInvoice(line))
    .map((line) => line.id);
  const linkedInvoiceCount = orderLines.value
    .filter((line) => ids.includes(line.id) && hasActiveLinkedInvoice(line))
    .length;
  if (linkedInvoiceCount > 0) {
    await showAlert("已关联开票信息，请先取消开票信息再取消订单。");
    return;
  }
  if (!eligibleIds.length) {
    await showAlert("所选订单行当前状态不允许取消");
    return;
  }

  if (!(await showConfirm("是否要取消此订单？"))) {
    return;
  }

  try {
    for (const id of eligibleIds) {
      await updateOrderStatus(id, "CUSTOMER_CANCELLED");
    }
    importMessage.value = `已取消 ${eligibleIds.length} 条订单行`;
    selectedOrderLineIds.value = selectedOrderLineIds.value.filter((id) => !eligibleIds.includes(id));
    await loadOrderLines();
  } catch (error) {
    importMessage.value = error.message || "取消订单失败";
  }
}

async function handleDeleteSelected() {
  const ids = selectedVisibleOrderLineIds.value;
  if (!ids.length) {
    importMessage.value = "请先选择要删除的订单行";
    return;
  }
  if (!(await showConfirm(`是否确认删除 ${ids.length} 条记录？`))) {
    return;
  }
  try {
    await deleteOrderLines(ids);
    importMessage.value = `已删除 ${ids.length} 条订单行`;
    selectedOrderLineIds.value = [];
    await loadOrderLines();
  } catch (error) {
    importMessage.value = error.message || "删除订单行失败";
  }
}

async function openDetail(lineId) {
  detailVisible.value = true;
  detailLoading.value = true;
  detailError.value = "";
  detailAttachments.value = [];
  detailActiveTab.value = "basic";

  try {
    const line = await getOrderLine(lineId);
    detailLine.value = line;
    detailForm.assignee = line.assignee || "";
    detailForm.supplierId = line.supplierId ? String(line.supplierId) : "";
    detailForm.costPrice = line.costPrice != null ? String(line.costPrice) : "";
    detailForm.unit = line.unit || "";
    detailForm.remarks = line.remarks || "";
    statusUpdate.value = line.status;
    detailAttachments.value = await fetchAttachments(lineId);
  } catch (error) {
    detailError.value = error.message || "加载订单详情失败";
    detailLine.value = null;
  } finally {
    detailLoading.value = false;
  }
}

function closeDetail() {
  detailVisible.value = false;
  detailLine.value = null;
  detailAttachments.value = [];
  detailError.value = "";
  detailActiveTab.value = "basic";
}

async function saveDetail() {
  if (!detailLine.value) {
    return;
  }

  detailSubmitting.value = true;
  detailError.value = "";

  try {
    const updated = await updateOrderLine(detailLine.value.id, {
      assignee: detailForm.assignee.trim(),
      supplierId: detailForm.supplierId ? Number(detailForm.supplierId) : null,
      costPrice: detailForm.costPrice ? Number(detailForm.costPrice) : null,
      unit: detailForm.unit.trim(),
      remarks: detailForm.remarks.trim(),
    });
    detailLine.value = updated;
    await loadOrderLines();
  } catch (error) {
    detailError.value = error.message || "保存失败";
  } finally {
    detailSubmitting.value = false;
  }
}

async function applyStatusUpdate() {
  if (!detailLine.value || !statusUpdate.value) {
    return;
  }

  detailSubmitting.value = true;
  detailError.value = "";

  try {
    const updated = await updateOrderStatus(detailLine.value.id, statusUpdate.value);
    detailLine.value = updated;
    await loadOrderLines();
  } catch (error) {
    detailError.value = error.message || "更新状态失败";
  } finally {
    detailSubmitting.value = false;
  }
}

function validateAttachmentFile(file) {
  if (!file) {
    return "附件不能为空";
  }
  if (file.size > MAX_ATTACHMENT_SIZE) {
    return `附件「${file.name}」大小不能超过5MB`;
  }
  return "";
}

async function uploadAttachmentsToLine(lineId, files) {
  const uploaded = [];
  const errors = [];
  for (const file of files) {
    const validationError = validateAttachmentFile(file);
    if (validationError) {
      errors.push(validationError);
      continue;
    }
    try {
      uploaded.push(await uploadAttachment(lineId, file));
    } catch (error) {
      errors.push(error.message || `附件「${file.name}」上传失败`);
    }
  }
  return { uploaded, errors };
}

function triggerListAttachmentUpload() {
  if (!selectedSingleOrderLineId.value) {
    importMessage.value = "请先选择一条订单行";
    return;
  }
  listAttachmentFileRef.value?.click();
}

async function refreshAttachmentGroup(lineId) {
  const attachments = await fetchAttachments(lineId);
  listAttachmentGroups.value = listAttachmentGroups.value.map((group) => (
    group.lineId === lineId ? { ...group, attachments } : group
  ));
}

async function openAttachmentsForLines(lines) {
  if (!lines.length) {
    importMessage.value = "请先选择要查看附件的订单行";
    return;
  }

  listAttachmentsVisible.value = true;
  listAttachmentsLoading.value = true;
  listAttachmentsError.value = "";
  listAttachmentGroups.value = [];

  try {
    listAttachmentGroups.value = await Promise.all(
      lines.map(async (line) => ({
        lineId: line.id,
        poNo1: line.poNo1 ?? "",
        poNo2: line.poNo2 ?? "",
        poNo3: line.poNo3 ?? "",
        attachments: await fetchAttachments(line.id),
      })),
    );
  } catch (error) {
    listAttachmentsError.value = error.message || "加载附件失败";
  } finally {
    listAttachmentsLoading.value = false;
  }
}

async function openLineAttachments(lineId) {
  const line = orderLines.value.find((item) => item.id === lineId) || { id: lineId };
  await openAttachmentsForLines([line]);
}

async function openSelectedAttachments() {
  const ids = selectedVisibleOrderLineIds.value;
  if (!ids.length) {
    importMessage.value = "请先选择要查看附件的订单行";
    return;
  }
  const lines = orderLines.value.filter((line) => ids.includes(line.id));
  await openAttachmentsForLines(lines);
}

function closeSelectedAttachments() {
  listAttachmentsVisible.value = false;
  listAttachmentsLoading.value = false;
  listAttachmentsError.value = "";
  listAttachmentGroups.value = [];
}

async function handleListAttachmentFile(event) {
  const files = Array.from(event.target.files || []);
  event.target.value = "";
  const lineId = selectedSingleOrderLineId.value;
  if (!files.length || !lineId) {
    return;
  }

  attachmentUploading.value = true;
  importMessage.value = "";
  try {
    const { uploaded, errors } = await uploadAttachmentsToLine(lineId, files);
    if (uploaded.length) {
      importMessage.value = `已成功上传 ${uploaded.length} 个附件`;
    }
    if (errors.length) {
      const errorText = errors.join("；");
      importMessage.value = importMessage.value
        ? `${importMessage.value}；${errorText}`
        : errorText;
    }
    if (detailVisible.value && detailLine.value?.id === lineId) {
      detailAttachments.value = await fetchAttachments(lineId);
    }
    if (listAttachmentsVisible.value && listAttachmentGroups.value.some((group) => group.lineId === lineId)) {
      await refreshAttachmentGroup(lineId);
    }
    await loadOrderLines();
  } finally {
    attachmentUploading.value = false;
  }
}

function triggerAttachmentUpload() {
  attachmentFileRef.value?.click();
}

async function handleAttachmentFile(event) {
  const files = Array.from(event.target.files || []);
  event.target.value = "";
  if (!files.length || !detailLine.value) {
    return;
  }

  detailError.value = "";
  const { uploaded, errors } = await uploadAttachmentsToLine(detailLine.value.id, files);
  if (uploaded.length) {
    detailAttachments.value.push(...uploaded);
  }
  if (errors.length) {
    detailError.value = errors.join("；");
  }
  if (uploaded.length) {
    await loadOrderLines();
  }
}

async function downloadAttachmentForLine(lineId, attachment, setError) {
  try {
    await downloadAttachment(lineId, attachment.id, attachment.fileName);
  } catch (error) {
    setError(error.message || "下载附件失败");
  }
}

async function deleteAttachmentForLine(lineId, attachmentId, setError) {
  if (!lineId) {
    return;
  }

  try {
    await deleteAttachment(lineId, attachmentId);
  } catch (error) {
    setError(error.message || "删除附件失败");
    throw error;
  }
}

async function handleDownloadAttachment(attachment) {
  if (!detailLine.value) {
    return;
  }
  await downloadAttachmentForLine(detailLine.value.id, attachment, (message) => {
    detailError.value = message;
  });
}

async function handleDeleteAttachment(attachmentId) {
  if (!detailLine.value) {
    return;
  }
  try {
    await deleteAttachmentForLine(detailLine.value.id, attachmentId, (message) => {
      detailError.value = message;
    });
    detailAttachments.value = detailAttachments.value.filter((item) => item.id !== attachmentId);
    if (listAttachmentsVisible.value) {
      listAttachmentGroups.value = listAttachmentGroups.value.map((group) => (
        group.lineId === detailLine.value.id
          ? { ...group, attachments: group.attachments.filter((item) => item.id !== attachmentId) }
          : group
      ));
    }
    await loadOrderLines();
  } catch {
    // Error message is set in deleteAttachmentForLine.
  }
}

async function handleDownloadListAttachment(lineId, attachment) {
  if (!lineId) {
    return;
  }
  await downloadAttachmentForLine(lineId, attachment, (message) => {
    listAttachmentsError.value = message;
  });
}

async function handleDeleteListAttachment(lineId, attachmentId) {
  if (!lineId) {
    return;
  }
  try {
    await deleteAttachmentForLine(lineId, attachmentId, (message) => {
      listAttachmentsError.value = message;
    });
    listAttachmentGroups.value = listAttachmentGroups.value.map((group) => (
      group.lineId === lineId
        ? { ...group, attachments: group.attachments.filter((item) => item.id !== attachmentId) }
        : group
    ));
    if (detailVisible.value && detailLine.value?.id === lineId) {
      detailAttachments.value = detailAttachments.value.filter((item) => item.id !== attachmentId);
    }
    await loadOrderLines();
  } catch {
    // Error message is set in deleteAttachmentForLine.
  }
}

watch(
  () => props.focusTarget?.token,
  () => {
    if (props.focusTarget?.orderNo) {
      applyFocusTarget(props.focusTarget);
    } else {
      clearFocusTarget();
    }
  }
);

onMounted(async () => {
  await loadReferenceData();
  if (props.focusTarget?.orderNo) {
    await applyFocusTarget(props.focusTarget);
  } else {
    await loadOrderLines();
  }
});
</script>

<template>
  <section class="panel order-lines-page" data-test="order-lines-page">
    <template v-if="showListSection">
    <form class="order-lines-toolbar" @submit.prevent="handleSearch">
      <div class="order-lines-toolbar-filters">
        <OrderLinesLinkedFilter
          ref="linkedFilterRef"
          :filters="filters"
          :customers="customers"
          :status-options="statusOptions"
          :invoice-completion-options="invoiceCompletionOptions"
          @search="handleSearch"
          @reset="resetFilters"
        >
          <template #after-reset>
            <button
              class="ghost-action order-lines-filter-btn order-lines-advanced-trigger"
              data-test="orders-advanced-search-toggle"
              type="button"
              @click="toggleAdvancedPanel"
            >
              高级查询<span v-if="activeAdvancedConditions.length">({{ activeAdvancedConditions.length }})</span>
            </button>
          </template>
        </OrderLinesLinkedFilter>
        <div v-if="advancedPanelVisible" class="order-lines-advanced-panel" data-test="orders-advanced-search-panel">
          <div class="order-lines-advanced-head">
            <strong>高级查询</strong>
            <button class="order-lines-icon-btn" type="button" aria-label="关闭高级查询" @click="advancedPanelVisible = false">×</button>
          </div>
          <div class="order-lines-advanced-body">
            <div
              v-for="(condition, index) in advancedConditions"
              :key="index"
              class="order-lines-advanced-condition"
            >
              <select
                v-model="condition.field"
                data-test="orders-advanced-field"
                @change="resetAdvancedConditionValue(condition)"
              >
                <option v-for="field in advancedFieldOptions" :key="field.value" :value="field.value">
                  {{ field.label }}
                </option>
              </select>
              <div v-if="getAdvancedInputType(condition) === 'dateRange'" class="order-lines-advanced-date-range">
                <input
                  v-model="condition.valueFrom"
                  data-test="orders-advanced-date-from"
                  type="date"
                  aria-label="开始日期"
                  @keyup.enter="applyAdvancedConditions"
                >
                <span>至</span>
                <input
                  v-model="condition.valueTo"
                  data-test="orders-advanced-date-to"
                  type="date"
                  aria-label="结束日期"
                  @keyup.enter="applyAdvancedConditions"
                >
              </div>
              <select
                v-else-if="getAdvancedInputType(condition) === 'select'"
                v-model="condition.value"
                data-test="orders-advanced-value"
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
                data-test="orders-advanced-value"
                type="text"
                placeholder="输入筛选值"
                @keyup.enter="applyAdvancedConditions"
              >
              <button
                class="order-lines-btn order-lines-btn-outline order-lines-advanced-remove"
                type="button"
                data-test="orders-advanced-remove"
                @click="removeAdvancedCondition(index)"
              >
                删除
              </button>
            </div>
            <p v-if="!advancedConditions.length" class="order-lines-advanced-empty">暂无高级查询条件</p>
          </div>
          <div class="order-lines-advanced-actions">
            <button class="order-lines-btn order-lines-btn-outline" type="button" data-test="orders-advanced-add" @click="addAdvancedCondition">
              新增条件
            </button>
            <button class="order-lines-btn order-lines-btn-outline" type="button" data-test="orders-advanced-clear" @click="clearAdvancedConditions">
              清空全部条件
            </button>
            <button class="order-lines-btn order-lines-btn-outline" type="button" @click="advancedPanelVisible = false">
              关闭
            </button>
            <button class="order-lines-btn order-lines-btn-accent" type="button" data-test="orders-advanced-confirm" @click="applyAdvancedConditions">
              确认
            </button>
          </div>
        </div>
      </div>

      <div class="order-lines-toolbar-actions" role="toolbar" aria-label="订单行操作">
        <button
          class="order-lines-btn order-lines-btn-accent"
          data-test="orders-entry-button"
          type="button"
          @click="openEntryForm"
        >
          录入
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-download-template"
          type="button"
          @click="handleDownloadTemplate"
        >
          下载模板
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-export-button"
          type="button"
          @click="handleExport"
        >
          {{ selectedVisibleOrderLineIds.length ? `导出选中(${selectedVisibleOrderLineIds.length})` : "导出Excel" }}
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-print-delivery-note"
          type="button"
          @click="handlePrintDeliveryNote"
        >
          {{ selectedVisibleOrderLineIds.length ? `打印送货单(${selectedVisibleOrderLineIds.length})` : "打印送货单" }}
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-upload-attachment-button"
          type="button"
          :disabled="!selectedSingleOrderLineId || attachmentUploading"
          @click="triggerListAttachmentUpload"
        >
          {{ attachmentUploading ? "上传中…" : "上传附件" }}
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-view-attachments-button"
          type="button"
          :disabled="selectedVisibleOrderLineIds.length === 0"
          @click="openSelectedAttachments"
        >
          {{ selectedVisibleOrderLineIds.length > 1
            ? `查看附件(${selectedVisibleOrderLineIds.length})`
            : "查看附件" }}
        </button>
        <button
          v-if="canDeliverOrders"
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-deliver-button"
          type="button"
          :disabled="selectedVisibleOrderLineIds.length === 0"
          @click="handleDeliverSelected"
        >
          {{ selectedVisibleOrderLineIds.length ? `送货(${selectedVisibleOrderLineIds.length})` : "送货" }}
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-cancel-button"
          type="button"
          :disabled="selectedVisibleOrderLineIds.length === 0"
          @click="handleCancelSelected"
        >
          {{ selectedVisibleOrderLineIds.length ? `订单取消(${selectedVisibleOrderLineIds.length})` : "订单取消" }}
        </button>
        <button
          class="order-lines-btn order-lines-btn-outline"
          data-test="orders-delete-button"
          type="button"
          :disabled="selectedVisibleOrderLineIds.length === 0"
          @click="handleDeleteSelected"
        >
          删除选中({{ selectedVisibleOrderLineIds.length }})
        </button>
        <button
          class="order-lines-btn order-lines-btn-accent"
          data-test="orders-import-button"
          type="button"
          :disabled="importing"
          @click="triggerImport"
        >
          {{ importing ? "导入中…" : "导入Excel" }}
        </button>
        <input
          ref="listAttachmentFileRef"
          class="hidden-file-input"
          data-test="orders-list-attachment-file"
          type="file"
          multiple
          @change="handleListAttachmentFile"
        />
        <input
          ref="importFileRef"
          class="hidden-file-input"
          data-test="orders-import-file"
          type="file"
          accept=".xlsx,.xls"
          @change="handleImportFile"
        />
      </div>
    </form>

    <p v-if="entryMessage" class="page-hint" data-test="orders-entry-message">{{ entryMessage }}</p>
    <p v-if="importMessage" class="page-hint" data-test="orders-import-message">{{ importMessage }}</p>
    <div
      v-if="importErrorsVisible && importErrors.length"
      class="import-errors-panel"
      data-test="orders-import-errors"
    >
      <div class="import-errors-head">
        <h3>订单导入错误明细</h3>
        <button
          class="primary-action"
          data-test="orders-import-errors-confirm"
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
              <td>{{ error.rowNum || "—" }}</td>
              <td>{{ error.field || "—" }}</td>
              <td>
                <button
                  v-if="shouldOpenImportErrorDetail(error.rawValue)"
                  type="button"
                  class="order-lines-cell-text"
                  :data-test="`orders-import-error-raw-${index}`"
                  @click="openImportCellDetail('原始值', error.rawValue)"
                >
                  {{ truncatePreview(error.rawValue) }}
                </button>
                <span v-else>{{ truncatePreview(error.rawValue) }}</span>
              </td>
              <td>
                <button
                  v-if="shouldOpenImportErrorDetail(error.message)"
                  type="button"
                  class="order-lines-cell-text import-error-message"
                  :data-test="`orders-import-error-message-${index}`"
                  @click="openImportCellDetail('错误原因', error.message)"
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
          data-test="orders-import-errors-more"
          type="button"
          @click="openAllImportErrors"
        >
          ...更多（还有 {{ hiddenImportErrorCount }} 条）
        </button>
      </div>
    </div>
    <p v-if="pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="loading" class="page-hint">正在加载订单行…</p>

    <div class="order-lines-table-toolbar">
      <div class="order-lines-summary" aria-label="订单行摘要">
        <span>共 <strong>{{ orderLineSummary.total }}</strong> 条订单行</span>
        <span>当前页 <strong>{{ orderLineSummary.currentPage }}</strong> 条</span>
        <span>已订货 <strong>{{ orderLineSummary.ordered }}</strong> 条</span>
        <span>已到货 <strong>{{ orderLineSummary.arrived }}</strong> 条</span>
        <span>已发货 <strong>{{ orderLineSummary.shipped }}</strong> 条</span>
      </div>

      <div class="ledger-freeze-panel" data-test="orders-freeze-panel">
        <div class="ledger-freeze-head">
          <button
            class="order-lines-btn order-lines-btn-outline ghost-action"
            data-test="orders-freeze-toggle"
            type="button"
            @click="freezePanelVisible = !freezePanelVisible"
          >
            {{ freezePanelVisible ? "收起字段冻结" : "字段冻结" }}
          </button>
          <span v-if="activeFrozenColumnOrder.length > 1" class="ledger-freeze-summary">
            已冻结 {{ activeFrozenColumnOrder.length }} 列
          </span>
          <button
            v-if="freezePanelVisible && frozenColumnKeys.length"
            class="order-lines-btn order-lines-btn-outline"
            data-test="orders-freeze-reset"
            type="button"
            @click="resetFrozenColumns"
          >
            恢复默认
          </button>
        </div>
      </div>
    </div>

    <div v-if="freezePanelVisible" class="ledger-freeze-options order-lines-freeze-options">
      <label class="ledger-freeze-option locked">
        <input type="checkbox" checked disabled data-test="orders-freeze-serial" />
        <span>编号</span>
        <small>默认冻结</small>
      </label>
      <label
        v-for="column in tableLedgerColumns"
        :key="`freeze-${column.key}`"
        class="ledger-freeze-option"
      >
        <input
          type="checkbox"
          :checked="isColumnFrozen(column.key)"
          :data-test="`orders-freeze-${column.key}`"
          @change="setColumnFrozen(column.key, $event.target.checked)"
        />
        <span>{{ column.label }}</span>
      </label>
    </div>

    <div class="table-wrap ledger-table-wrap">
      <table data-test="orders-table" class="ledger-table">
        <thead>
          <tr>
            <th
              :class="frozenCellClass('serial')"
              :style="frozenColumnStyle('serial')"
            >
              <label class="ledger-select-cell">
                <input
                  type="checkbox"
                  data-test="orders-select-all"
                  :checked="isAllVisibleOrderLinesSelected"
                  :disabled="orderLines.length === 0"
                  @change="setAllVisibleOrderLinesSelected($event.target.checked)"
                />
                <span>编号</span>
              </label>
            </th>
            <th
              v-for="column in tableLedgerColumns"
              :key="column.key"
              :class="frozenCellClass(isColumnFrozen(column.key) ? column.key : null)"
              :style="isColumnFrozen(column.key) ? frozenColumnStyle(column.key) : undefined"
            >
              {{ column.label }}
            </th>
            <th class="ledger-col-actions">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && orderLines.length === 0">
            <td :colspan="tableLedgerColumns.length + 2" class="empty-row">暂无订单行</td>
          </tr>
          <tr
            v-for="(line, index) in orderLines"
            :key="line.id"
            :class="{ 'order-line-focused-row': focusedOrderLineId === line.id }"
            :data-order-line-id="line.id"
          >
            <td
              :class="frozenCellClass('serial')"
              :style="frozenColumnStyle('serial')"
            >
              <label class="ledger-select-cell">
                <input
                  type="checkbox"
                  :data-test="`orders-select-${line.id}`"
                  :checked="isOrderLineSelected(line.id)"
                  @change="setOrderLineSelected(line.id, $event.target.checked)"
                />
                <span>{{ lineSerialNo(index) }}</span>
              </label>
            </td>
            <td
              v-for="column in tableLedgerColumns"
              :key="`${line.id}-${column.key}`"
              :class="frozenCellClass(isColumnFrozen(column.key) ? column.key : null)"
              :style="isColumnFrozen(column.key) ? frozenColumnStyle(column.key) : undefined"
            >
              <span v-if="column.key === 'statusLabel'" class="tag" :class="statusTagClass(line.status)">
                {{ formatLedgerCell(line, column) }}
              </span>
              <span v-else-if="column.key === 'commissionRates'" class="commission-tags">
                <template v-if="Array.isArray(line.commissionRates) && line.commissionRates.length">
                  <span
                    v-for="(rate, rateIndex) in line.commissionRates"
                    :key="`${line.id}-commission-${rateIndex}`"
                    class="commission-tag"
                  >
                    {{ commissionTagText(rate) }}
                  </span>
                </template>
                <template v-else>—</template>
              </span>
              <span v-else-if="column.key === 'attachmentNote'">
                <button
                  v-if="line.attachmentCount > 0"
                  type="button"
                  class="attachment-count-link"
                  :data-test="`orders-attachment-link-${line.id}`"
                  @click="openLineAttachments(line.id)"
                >
                  有{{ line.attachmentCount }}个附件
                </button>
                <template v-else>{{ formatLedgerCell(line, column) }}</template>
              </span>
              <span v-else-if="column.multiline" class="ledger-multiline-cell">
                {{ formatLedgerCell(line, column) }}
              </span>
              <template v-else>{{ formatLedgerCell(line, column) }}</template>
            </td>
            <td class="ledger-col-actions">
              <button
                class="ghost-action table-action"
                :data-test="`orders-view-${line.id}`"
                type="button"
                @click="openDetail(line.id)"
              >
                编辑
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="!loading && pagination.totalElements > 0" class="pagination" data-test="orders-pagination">
      <button
        class="ghost-action"
        data-test="orders-prev-page"
        type="button"
        :disabled="pagination.page <= 0"
        @click="goToPage(pagination.page - 1)"
      >
        上一页
      </button>
      <span data-test="orders-page-info">
        第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）
      </span>
      <label class="pagination-size">
        每页
        <select
          data-test="orders-page-size"
          :value="pagination.size"
          @change="changePageSize(Number($event.target.value))"
        >
          <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
        </select>
      </label>
      <button
        class="ghost-action"
        data-test="orders-next-page"
        type="button"
        :disabled="pagination.page >= pagination.totalPages - 1"
        @click="goToPage(pagination.page + 1)"
      >
        下一页
      </button>
    </div>
    </template>

    <div v-else class="order-entry-view" data-test="order-entry-view">
      <div class="order-entry-card customer-form-card">
        <div class="panel-head compact-head order-entry-head">
          <div>
            <h2>录入订单行</h2>
            <p>按页签填写基础信息、客户资料、SKU资料与供应商资料，完成后保存返回列表。</p>
          </div>
          <button class="ghost-action" data-test="order-entry-close" type="button" @click="closeEntryForm">
            返回列表
          </button>
        </div>

        <p v-if="entryError" class="form-error" role="alert">{{ entryError }}</p>

        <div class="entry-tabs" role="tablist" aria-label="录入订单行页签">
          <button
            v-for="tab in entryTabs"
            :key="tab.id"
            class="entry-tab"
            :class="{ active: entryActiveTab === tab.id }"
            :data-test="`order-entry-tab-${tab.id}`"
            type="button"
            role="tab"
            :aria-selected="entryActiveTab === tab.id"
            @click="entryActiveTab = tab.id"
          >
            {{ tab.label }}
          </button>
        </div>

        <form class="customer-form entry-form compact-form-4" data-test="order-entry-form" @submit.prevent="handleEntrySubmit">
          <div v-show="entryActiveTab === 'basic'" class="entry-tab-panel entry-section-card" data-test="order-entry-panel-basic">
            <h3 class="entry-section-title">基础信息</h3>
            <label>
              {{ colLabel("orderDate") }} *
              <input v-model="entryForm.orderDate" data-test="order-entry-order-date" type="date" required />
            </label>
            <label>
              {{ colLabel("invoiceDate") }}
              <input v-model="entryForm.invoiceDate" data-test="order-entry-invoice-date" type="date" />
            </label>
            <label>
              {{ colLabel("salesGroup") }} *
              <select
                v-model="entryForm.salesGroup"
                data-test="order-entry-sales-group"
                required
                @change="onEntrySalesGroupChange"
              >
                <option value="">请选择采购组</option>
                <option v-for="shortName in salesGroupShortNameOptions" :key="shortName" :value="shortName">
                  {{ shortName }}
                </option>
              </select>
            </label>
            <label>
              {{ colLabel("assignee") }}
              <select
                v-model="entryForm.assignee"
                data-test="order-entry-assignee"
                :disabled="!entryForm.salesGroup"
              >
                <option value="">{{ entryForm.salesGroup ? "请选择销售负责人" : "请先选择采购组" }}</option>
                <option v-for="leader in entryAssigneeOptions" :key="leader" :value="leader">
                  {{ leader }}
                </option>
              </select>
            </label>
            <label>
              {{ colLabel("statusLabel") }}
              <select v-model="entryForm.status" data-test="order-entry-status">
                <option v-for="option in statusOptions.filter((o) => o.value)" :key="option.value" :value="option.value">
                  {{ option.label }}
                </option>
              </select>
            </label>
            <label>
              {{ colLabel("poNo1") }}
              <input v-model="entryForm.poNo1" data-test="order-entry-po1" />
            </label>
            <label>
              {{ colLabel("poNo2") }}
              <input v-model="entryForm.poNo2" data-test="order-entry-po2" />
            </label>
            <label>
              {{ colLabel("poNo3") }}
              <input v-model="entryForm.poNo3" data-test="order-entry-po3" />
            </label>
            <p class="entry-tab-hint span-4">PO编号1、PO编号2、PO编号3至少填写一项。</p>
            <label>
              {{ colLabel("quantity") }} *
              <input v-model="entryForm.quantity" data-test="order-entry-quantity" type="number" min="0" step="any" />
            </label>
            <label>
              {{ colLabel("salesPrice") }}
              <input v-model="entryForm.salesPrice" data-test="order-entry-sales-price" type="number" min="0" step="any" />
            </label>
            <label>
              {{ colLabel("costPrice") }}
              <input v-model="entryForm.costPrice" data-test="order-entry-cost-price" type="number" min="0" step="any" />
            </label>
            <label>
              {{ colLabel("salesAmount") }}
              <input
                :value="formatAmountPreview(entryCalculatedAmounts.salesAmount)"
                data-test="order-entry-sales-amount"
                readonly
                disabled
              />
            </label>
            <label>
              {{ colLabel("salesPriceInTax") }}
              <input
                :value="formatAmountPreview(entryCalculatedAmounts.salesPriceInTax)"
                data-test="order-entry-sales-price-in-tax"
                readonly
                disabled
              />
            </label>
            <label>
              {{ colLabel("salesAmountInTax") }}
              <input
                :value="formatAmountPreview(entryCalculatedAmounts.salesAmountInTax)"
                data-test="order-entry-sales-amount-in-tax"
                readonly
                disabled
              />
            </label>
            <label>
              {{ colLabel("costAmount") }}
              <input
                :value="formatAmountPreview(entryCalculatedAmounts.costAmount)"
                data-test="order-entry-cost-amount"
                readonly
                disabled
              />
            </label>
            <label>
              {{ colLabel("costPriceInTax") }}
              <input
                :value="formatAmountPreview(entryCalculatedAmounts.costPriceInTax)"
                data-test="order-entry-cost-price-in-tax"
                readonly
                disabled
              />
            </label>
            <label>
              {{ colLabel("costAmountInTax") }}
              <input
                :value="formatAmountPreview(entryCalculatedAmounts.costAmountInTax)"
                data-test="order-entry-cost-amount-in-tax"
                readonly
                disabled
              />
            </label>
            <label class="span-4">
              {{ colLabel("attachmentNote") }}
              <input v-model="entryForm.attachmentNote" data-test="order-entry-attachment-note" />
            </label>
            <label class="span-4">
              {{ colLabel("remarks") }}
              <input v-model="entryForm.remarks" data-test="order-entry-remarks" />
            </label>
          </div>

          <div v-show="entryActiveTab === 'customer'" class="entry-tab-panel entry-section-card" data-test="order-entry-panel-customer">
            <h3 class="entry-section-title">客户资料</h3>
            <label>
              {{ colLabel("customerName") }} *
              <select v-model="entryForm.customerId" data-test="order-entry-customer" required @change="onEntryCustomerChange">
                <option value="">请选择客户</option>
                <option v-for="customer in customers" :key="customer.id" :value="String(customer.id)">
                  {{ customer.customerName }}
                </option>
              </select>
            </label>
            <label>
              {{ colLabel("customerOrderDept") }}
              <input v-model="entryForm.customerOrderDept" data-test="order-entry-dept" />
            </label>
            <label>
              {{ colLabel("customerOrderContact") }}
              <input v-model="entryForm.customerOrderContact" data-test="order-entry-contact" />
            </label>
            <label>
              {{ colLabel("customerPurchaser") }}
              <input v-model="entryForm.customerPurchaser" data-test="order-entry-purchaser" />
            </label>
            <label class="span-4">
              {{ colLabel("customerDescription") }}
              <input v-model="entryForm.customerDescription" data-test="order-entry-description" />
            </label>
          </div>

          <div v-show="entryActiveTab === 'sku'" class="entry-tab-panel entry-section-card" data-test="order-entry-panel-sku">
            <h3 class="entry-section-title">SKU资料 *</h3>
            <p class="entry-tab-hint">请通过客户料号或商品ID选择、匹配有效的 SKU 商品资料。</p>
            <label>
              {{ colLabel("customerPartNo") }}
              <span class="field-with-action">
                <input
                  v-model="entryForm.customerPartNo"
                  data-test="order-entry-part-no"
                  @change="handleSkuPartNoChange"
                  @blur="handleSkuPartNoChange"
                />
                <button class="inline-select-action" data-test="order-entry-open-sku-picker-part-no" type="button" @click="openSkuPicker">
                  选择
                </button>
              </span>
            </label>
            <label>
              {{ colLabel("productId") }}
              <span class="field-with-action">
                <input
                  v-model="entryForm.productId"
                  data-test="order-entry-product-id"
                  @change="handleSkuProductIdChange"
                  @blur="handleSkuProductIdChange"
                />
                <button class="inline-select-action" data-test="order-entry-open-sku-picker-product-id" type="button" @click="openSkuPicker">
                  选择
                </button>
              </span>
            </label>
            <label>
              {{ colLabel("productName") }}
              <input v-model="entryForm.productName" data-test="order-entry-product-name" readonly disabled />
            </label>
            <label>
              {{ colLabel("model") }}
              <input v-model="entryForm.model" data-test="order-entry-model" />
            </label>
            <label>
              {{ colLabel("brand") }}
              <input v-model="entryForm.brand" data-test="order-entry-brand" />
            </label>
            <label>
              {{ colLabel("unit") }}
              <input v-model="entryForm.unit" data-test="order-entry-unit" />
            </label>
            <div class="form-actions span-4 entry-tab-actions">
              <button class="ghost-action" data-test="order-entry-match-sku" type="button" @click="handleMatchSku">
                匹配商品
              </button>
            </div>
          </div>

          <div v-show="entryActiveTab === 'supplier'" class="entry-tab-panel entry-section-card" data-test="order-entry-panel-supplier">
            <h3 class="entry-section-title">供应商资料</h3>
            <label>
              {{ colLabel("supplierName") }}
              <select v-model="entryForm.supplierId" data-test="order-entry-supplier">
                <option value="">无</option>
                <option v-for="supplier in suppliers" :key="supplier.id" :value="String(supplier.id)">
                  {{ supplier.supplierName }}
                </option>
              </select>
            </label>
          </div>

          <div class="form-actions span-4 entry-form-actions">
            <button class="order-lines-btn order-lines-btn-outline" data-test="order-entry-cancel" type="button" @click="closeEntryForm">
              取消
            </button>
            <button class="primary-action" data-test="order-entry-submit" type="submit" :disabled="entrySubmitting">
              {{ entrySubmitting ? "保存中…" : "保存录入" }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <div v-if="skuPickerVisible" class="modal-backdrop" data-test="order-entry-sku-picker" @click.self="closeSkuPicker">
      <div class="modal-card sku-picker-modal">
        <div class="panel-head compact-head">
          <h3>选择SKU</h3>
          <button class="ghost-action" data-test="order-entry-close-sku-picker" type="button" @click="closeSkuPicker">
            关闭
          </button>
        </div>
        <div class="sku-picker-toolbar">
          <label>
            客户料号
            <input
              v-model="skuPickerFilters.customerPartNo"
              data-test="order-entry-sku-picker-part-no"
              @keyup.enter="searchSkuPicker"
            />
          </label>
          <label>
            商品ID
            <input
              v-model="skuPickerFilters.productId"
              data-test="order-entry-sku-picker-product-id"
              @keyup.enter="searchSkuPicker"
            />
          </label>
          <label>
            商品名称
            <input
              v-model="skuPickerFilters.productName"
              data-test="order-entry-sku-picker-product-name"
              @keyup.enter="searchSkuPicker"
            />
          </label>
          <button class="primary-action" data-test="order-entry-sku-picker-search" type="button" @click="searchSkuPicker">
            查询
          </button>
        </div>
        <div class="table-wrap sku-picker-table-wrap">
          <table data-test="order-entry-sku-picker-table">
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
              <tr v-else-if="skuOptions.length === 0">
                <td colspan="7" class="empty-row">暂无SKU资料</td>
              </tr>
              <template v-else>
                <tr
                  v-for="sku in skuOptions"
                  :key="sku.id"
                  :class="{ selected: String(sku.id) === String(skuPickerSelectedId) }"
                  @click="chooseSkuInPicker(sku)"
                >
                <td>
                  <input
                    v-model="skuPickerSelectedId"
                    :value="String(sku.id)"
                    :data-test="`order-entry-select-sku-${sku.id}`"
                    name="order-entry-sku-picker-selection"
                    type="radio"
                    @click.stop
                  />
                </td>
                <td>{{ displayValue(sku.customerPartNo) }}</td>
                <td>{{ displayValue(sku.productId) }}</td>
                <td>{{ displayValue(sku.productName) }}</td>
                <td>{{ displayValue(sku.model) }}</td>
                <td>{{ displayValue(sku.brand) }}</td>
                <td>{{ displayValue(sku.unit) }}</td>
                </tr>
              </template>
            </tbody>
          </table>
        </div>
        <div class="sku-picker-footer">
          <div v-if="skuPickerPagination.totalElements > 0" class="pagination compact-pagination" data-test="order-entry-sku-picker-pagination">
            <button
              class="ghost-action"
              data-test="order-entry-sku-picker-prev"
              type="button"
              :disabled="skuPickerPagination.page <= 0 || skuOptionsLoading"
              @click="goToSkuPickerPage(skuPickerPagination.page - 1)"
            >
              上一页
            </button>
            <span data-test="order-entry-sku-picker-page-info">
              第 {{ skuPickerPagination.page + 1 }} / {{ skuPickerPagination.totalPages }} 页（共 {{ skuPickerPagination.totalElements }} 条）
            </span>
            <button
              class="ghost-action"
              data-test="order-entry-sku-picker-next"
              type="button"
              :disabled="skuPickerPagination.page >= skuPickerPagination.totalPages - 1 || skuOptionsLoading"
              @click="goToSkuPickerPage(skuPickerPagination.page + 1)"
            >
              下一页
            </button>
          </div>
          <div class="form-actions">
            <button class="ghost-action" data-test="order-entry-sku-picker-cancel" type="button" @click="closeSkuPicker">
              取消
            </button>
            <button
              class="primary-action"
              data-test="order-entry-sku-picker-confirm"
              type="button"
              :disabled="!skuPickerSelectedSku"
              @click="confirmSkuPicker"
            >
              确认
            </button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="detailVisible" class="modal-backdrop" data-test="order-detail-modal" @click.self="closeDetail">
      <div class="modal-card">
        <div class="panel-head compact-head">
          <h3>订单行详情</h3>
          <button class="ghost-action" data-test="order-detail-close" type="button" @click="closeDetail">关闭</button>
        </div>

        <p v-if="detailLoading" class="page-hint">正在加载详情…</p>
        <p v-if="detailError" class="form-error" role="alert">{{ detailError }}</p>

        <template v-if="detailLine && !detailLoading">
          <div class="entry-tabs" role="tablist" aria-label="订单行详情页签">
            <button
              v-for="tab in entryTabs"
              :key="`detail-tab-${tab.id}`"
              class="entry-tab"
              :class="{ active: detailActiveTab === tab.id }"
              :data-test="`order-detail-tab-${tab.id}`"
              type="button"
              role="tab"
              :aria-selected="detailActiveTab === tab.id"
              @click="detailActiveTab = tab.id"
            >
              {{ tab.label }}
            </button>
          </div>

          <form class="customer-form order-detail-form compact-form-4" data-test="order-detail-form" @submit.prevent="saveDetail">
            <div v-show="detailActiveTab === 'basic'" class="entry-tab-panel entry-section-card" data-test="order-detail-panel-basic">
            <h3 class="entry-section-title">基础信息</h3>
              <label>
                {{ colLabel("orderDate") }}
                <input :value="detailLine.orderDate || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("invoiceDate") }}
                <input :value="detailLine.invoiceDate || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("salesGroup") }}
                <input :value="detailLine.salesGroup || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("assignee") }}
                <select v-model="detailForm.assignee" data-test="order-detail-assignee">
                  <option value="">请选择销售负责人</option>
                  <option v-for="leader in detailAssigneeOptions" :key="leader" :value="leader">
                    {{ leader }}
                  </option>
                </select>
              </label>
              <label>
                {{ colLabel("statusLabel") }}
                <select v-model="statusUpdate" data-test="order-detail-status">
                  <option v-for="option in statusOptions.filter((o) => o.value)" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
              </label>
              <label>
                {{ colLabel("poNo1") }}
                <input :value="detailLine.poNo1 || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("poNo2") }}
                <input :value="detailLine.poNo2 || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("poNo3") }}
                <input :value="detailLine.poNo3 || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("quantity") }}
                <input :value="detailLine.quantity ?? ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("salesPrice") }}
                <input :value="detailLine.salesPrice ?? ''" readonly disabled />
              </label>
              <label v-if="detailLine.showSensitiveFields">
                {{ colLabel("costPrice") }}
                <input v-model="detailForm.costPrice" data-test="order-detail-cost" />
              </label>
              <label>
                {{ colLabel("salesAmount") }}
                <input
                  :value="formatAmountPreview(detailCalculatedAmounts.salesAmount)"
                  data-test="order-detail-sales-amount"
                  readonly
                  disabled
                />
              </label>
              <label>
                {{ colLabel("salesPriceInTax") }}
                <input
                  :value="formatAmountPreview(detailCalculatedAmounts.salesPriceInTax)"
                  data-test="order-detail-sales-price-in-tax"
                  readonly
                  disabled
                />
              </label>
              <label>
                {{ colLabel("salesAmountInTax") }}
                <input
                  :value="formatAmountPreview(detailCalculatedAmounts.salesAmountInTax)"
                  data-test="order-detail-sales-amount-in-tax"
                  readonly
                  disabled
                />
              </label>
              <label v-if="detailLine.showSensitiveFields">
                {{ colLabel("costAmount") }}
                <input
                  :value="formatAmountPreview(detailCalculatedAmounts.costAmount)"
                  data-test="order-detail-cost-amount"
                  readonly
                  disabled
                />
              </label>
              <label v-if="detailLine.showSensitiveFields">
                {{ colLabel("costPriceInTax") }}
                <input
                  :value="formatAmountPreview(detailCalculatedAmounts.costPriceInTax)"
                  data-test="order-detail-cost-price-in-tax"
                  readonly
                  disabled
                />
              </label>
              <label v-if="detailLine.showSensitiveFields">
                {{ colLabel("costAmountInTax") }}
                <input
                  :value="formatAmountPreview(detailCalculatedAmounts.costAmountInTax)"
                  data-test="order-detail-cost-amount-in-tax"
                  readonly
                  disabled
                />
              </label>
              <label class="span-4">
                {{ colLabel("attachmentNote") }}
                <input :value="detailLine.attachmentNote || ''" readonly disabled />
              </label>
              <label class="span-4">
                {{ colLabel("remarks") }}
                <input v-model="detailForm.remarks" data-test="order-detail-remarks" />
              </label>
              <div class="form-actions span-4 detail-status-action">
                <button
                  class="ghost-action"
                  data-test="order-detail-status-submit"
                  type="button"
                  :disabled="detailSubmitting"
                  @click="applyStatusUpdate"
                >
                  更新状态
                </button>
              </div>
            </div>

            <div v-show="detailActiveTab === 'customer'" class="entry-tab-panel entry-section-card" data-test="order-detail-panel-customer">
              <h3 class="entry-section-title">客户资料</h3>
              <label>
                {{ colLabel("customerName") }}
                <input :value="detailLine.customerName || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("customerOrderDept") }}
                <input :value="detailLine.customerOrderDept || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("customerOrderContact") }}
                <input :value="detailLine.customerOrderContact || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("customerPurchaser") }}
                <input :value="detailLine.customerPurchaser || ''" readonly disabled />
              </label>
              <label class="span-4">
                {{ colLabel("customerDescription") }}
                <input :value="detailLine.customerDescription || ''" readonly disabled />
              </label>
            </div>

            <div v-show="detailActiveTab === 'sku'" class="entry-tab-panel entry-section-card" data-test="order-detail-panel-sku">
              <h3 class="entry-section-title">SKU资料</h3>
              <label>
                {{ colLabel("customerPartNo") }}
                <input :value="detailLine.customerPartNo || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("productId") }}
                <input :value="detailLine.productId || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("productName") }}
                <input :value="detailLine.productName || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("model") }}
                <input :value="detailLine.model || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("brand") }}
                <input :value="detailLine.brand || ''" readonly disabled />
              </label>
              <label>
                {{ colLabel("unit") }}
                <input v-model="detailForm.unit" data-test="order-detail-unit" />
              </label>
            </div>

            <div v-show="detailActiveTab === 'supplier'" class="entry-tab-panel entry-section-card" data-test="order-detail-panel-supplier">
              <h3 class="entry-section-title">供应商资料</h3>
              <label>
                {{ colLabel("supplierName") }}
                <select v-model="detailForm.supplierId" data-test="order-detail-supplier">
                  <option value="">无</option>
                  <option v-for="supplier in suppliers" :key="supplier.id" :value="String(supplier.id)">
                    {{ supplier.supplierName }}
                  </option>
                </select>
              </label>
            </div>

            <div class="form-actions span-4">
              <button class="primary-action" data-test="order-detail-save" type="submit" :disabled="detailSubmitting">
                保存修改
              </button>
            </div>
          </form>

          <div class="detail-section">
            <div class="panel-head compact-head">
              <h4>附件</h4>
              <button class="ghost-action" data-test="order-attachment-upload" type="button" @click="triggerAttachmentUpload">
                上传附件
              </button>
              <input
                ref="attachmentFileRef"
                class="hidden-file-input"
                data-test="order-attachment-file"
                type="file"
                multiple
                @change="handleAttachmentFile"
              />
            </div>
            <p class="page-hint attachment-upload-hint">支持多选上传，单个附件不超过5MB</p>
            <ul v-if="detailAttachments.length" class="attachment-list" data-test="order-attachments-list">
              <li v-for="attachment in detailAttachments" :key="attachment.id">
                <span>{{ attachment.fileName }}</span>
                <button
                  class="ghost-action table-action"
                  type="button"
                  @click="handleDownloadAttachment(attachment)"
                >
                  下载
                </button>
                <button
                  class="ghost-action table-action"
                  :data-test="`order-attachment-delete-${attachment.id}`"
                  type="button"
                  @click="handleDeleteAttachment(attachment.id)"
                >
                  删除
                </button>
              </li>
            </ul>
            <p v-else class="page-hint">暂无附件</p>
          </div>

        </template>
      </div>
    </div>

    <div
      v-if="listAttachmentsVisible"
      class="modal-backdrop"
      data-test="orders-attachments-modal"
      @click.self="closeSelectedAttachments"
    >
      <div class="modal-card order-attachments-modal">
        <div class="panel-head compact-head">
          <h3>
            附件
            <span v-if="listAttachmentGroups.length > 1" class="attachment-modal-subtitle">
              （已选 {{ listAttachmentGroups.length }} 条）
            </span>
          </h3>
          <button
            class="ghost-action"
            data-test="orders-attachments-close"
            type="button"
            @click="closeSelectedAttachments"
          >
            关闭
          </button>
        </div>
        <p v-if="listAttachmentsError" class="page-error" role="alert">{{ listAttachmentsError }}</p>
        <p v-else-if="listAttachmentsLoading" class="page-hint">正在加载附件…</p>
        <div
          v-else-if="listAttachmentTableGroups.length"
          class="table-wrap attachment-modal-table-wrap"
        >
          <table class="attachment-modal-table" data-test="orders-attachments-list">
            <thead>
              <tr>
                <th>{{ colLabel("poNo1") }}</th>
                <th>{{ colLabel("poNo2") }}</th>
                <th>{{ colLabel("poNo3") }}</th>
                <th>{{ colLabel("attachmentNote") }}</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <template v-for="group in listAttachmentTableGroups" :key="group.lineId">
                <tr
                  v-for="(attachment, attachmentIndex) in group.attachments"
                  :key="attachment ? `${group.lineId}-${attachment.id}` : `empty-${group.lineId}`"
                  :data-test="`orders-attachment-row-${group.lineId}${attachment ? `-${attachment.id}` : ''}`"
                >
                  <td
                    v-if="attachmentIndex === 0"
                    :rowspan="group.rowSpan"
                    class="attachment-modal-po-cell"
                    :data-test="`orders-attachment-po1-${group.lineId}`"
                  >
                    {{ displayValue(group.poNo1) }}
                  </td>
                  <td
                    v-if="attachmentIndex === 0"
                    :rowspan="group.rowSpan"
                    class="attachment-modal-po-cell"
                    :data-test="`orders-attachment-po2-${group.lineId}`"
                  >
                    {{ displayValue(group.poNo2) }}
                  </td>
                  <td
                    v-if="attachmentIndex === 0"
                    :rowspan="group.rowSpan"
                    class="attachment-modal-po-cell"
                    :data-test="`orders-attachment-po3-${group.lineId}`"
                  >
                    {{ displayValue(group.poNo3) }}
                  </td>
                  <td>{{ attachment ? attachment.fileName : "-" }}</td>
                  <td class="attachment-modal-actions">
                    <template v-if="attachment">
                      <button
                        class="ghost-action table-action"
                        :data-test="`orders-attachment-download-${group.lineId}-${attachment.id}`"
                        type="button"
                        @click="handleDownloadListAttachment(group.lineId, attachment)"
                      >
                        下载
                      </button>
                      <button
                        class="ghost-action table-action"
                        :data-test="`orders-attachment-delete-${group.lineId}-${attachment.id}`"
                        type="button"
                        @click="handleDeleteListAttachment(group.lineId, attachment.id)"
                      >
                        删除
                      </button>
                    </template>
                    <template v-else>—</template>
                  </td>
                </tr>
              </template>
            </tbody>
          </table>
        </div>
        <p v-else class="page-hint" data-test="orders-attachments-empty">暂无附件</p>
      </div>
    </div>

    <div
      v-if="importErrorsAllVisible"
      class="modal-backdrop"
      data-test="orders-import-errors-all-modal"
      @click.self="closeAllImportErrors"
    >
      <div class="modal-card import-errors-modal">
        <div class="panel-head compact-head">
          <h3>订单导入错误明细（共 {{ importErrors.length }} 条）</h3>
          <button
            class="ghost-action"
            data-test="orders-import-errors-all-close"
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
                <td>{{ error.rowNum || "—" }}</td>
                <td>{{ error.field || "—" }}</td>
                <td>{{ truncatePreview(error.rawValue) }}</td>
                <td class="import-error-message">{{ truncatePreview(error.message) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <div
      v-if="importCellDetail"
      class="modal-backdrop"
      data-test="orders-import-cell-detail-modal"
      @click.self="closeImportCellDetail"
    >
      <div class="modal-card order-lines-cell-detail-modal">
        <div class="panel-head compact-head">
          <h3>{{ importCellDetail.label }}</h3>
          <button
            class="ghost-action"
            data-test="orders-import-cell-detail-close"
            type="button"
            @click="closeImportCellDetail"
          >
            关闭
          </button>
        </div>
        <p class="order-lines-cell-detail-content" data-test="orders-import-cell-detail-content">
          {{ importCellDetail.value }}
        </p>
      </div>
    </div>
  </section>
</template>

<style scoped>
.order-lines-page {
  padding: 16px;
  background: rgba(255, 255, 255, 0.84);
  backdrop-filter: blur(16px);
}

.attachment-count-link {
  border: 0;
  padding: 0;
  background: transparent;
  color: #1677ff;
  font: inherit;
  cursor: pointer;
}

.attachment-count-link:hover {
  text-decoration: underline;
}

.attachment-modal-subtitle {
  margin-left: 6px;
  font-size: 14px;
  font-weight: 500;
  color: var(--jy-text-secondary, #5f6f6b);
}

.order-attachments-modal {
  width: min(960px, 92vw);
}

.attachment-modal-table-wrap {
  margin-top: 4px;
}

.attachment-modal-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.attachment-modal-table th,
.attachment-modal-table td {
  padding: 10px 12px;
  border-bottom: 1px solid rgba(22, 51, 47, 0.08);
  text-align: left;
  vertical-align: middle;
}

.attachment-modal-table th {
  font-weight: 700;
  color: var(--jy-text-primary);
  background: rgba(247, 250, 246, 0.92);
}

.attachment-modal-po-cell {
  vertical-align: middle;
  background: rgba(247, 250, 246, 0.5);
}

.attachment-modal-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  white-space: nowrap;
}

.order-lines-toolbar {
  display: grid;
  gap: 10px;
  margin-bottom: 10px;
  padding: 12px 14px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 16px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.94), rgba(247, 250, 246, 0.78)),
    radial-gradient(circle at top right, rgba(217, 141, 50, 0.06), transparent 42%);
}

.order-lines-toolbar-filters {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-start;
  gap: 8px;
  min-width: 0;
  width: 100%;
}

.order-lines-advanced-trigger {
  gap: 4px;
}

.order-lines-advanced-panel {
  position: absolute;
  z-index: 20;
  top: calc(100% + 8px);
  left: 0;
  display: grid;
  gap: 12px;
  width: min(760px, 100%);
  padding: 14px;
  border: 1px solid rgba(22, 51, 47, 0.14);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 18px 42px rgba(33, 42, 38, 0.14);
}

.order-lines-advanced-head,
.order-lines-advanced-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.order-lines-advanced-body {
  display: grid;
  gap: 8px;
}

.order-lines-advanced-condition {
  display: grid;
  grid-template-columns: minmax(150px, 220px) minmax(180px, 1fr) auto;
  gap: 8px;
  align-items: center;
}

.order-lines-advanced-condition select,
.order-lines-advanced-condition input,
.order-lines-advanced-date-range {
  width: 100%;
  height: 38px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: var(--jy-input-radius);
  background: #fff;
  color: var(--jy-text-primary);
  font: inherit;
  box-sizing: border-box;
}

.order-lines-advanced-condition select,
.order-lines-advanced-condition input {
  padding: 0 12px;
}

.order-lines-advanced-date-range {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  gap: 6px;
  align-items: center;
  padding: 0 8px;
}

.order-lines-advanced-date-range input {
  height: 30px;
  padding: 0 4px;
  border: 0;
}

.order-lines-advanced-date-range span {
  color: var(--jy-text-muted, #7a8985);
  font-size: 13px;
}

.order-lines-advanced-remove {
  min-width: 64px;
}

.order-lines-icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 50%;
  background: #fff;
  color: var(--jy-text-primary);
  cursor: pointer;
  font-size: 18px;
  line-height: 1;
}

.order-lines-advanced-empty {
  margin: 0;
  color: var(--jy-text-muted);
  font-size: 13px;
}

.order-lines-toolbar-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-start;
  gap: 8px;
  width: 100%;
  padding-top: 10px;
  border-top: 1px solid rgba(22, 51, 47, 0.08);
}

.order-lines-toolbar :deep(.order-lines-btn),
.order-lines-toolbar :deep(.order-lines-filter-btn),
.order-lines-table-toolbar .order-lines-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 38px;
  height: 38px;
  padding: 0 14px;
  border-radius: 14px;
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  touch-action: manipulation;
  transition:
    border-color 0.2s ease,
    background-color 0.2s ease,
    box-shadow 0.2s ease,
    color 0.2s ease;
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

.order-lines-btn-accent {
  border: 0;
  background: var(--jy-accent);
  color: var(--jy-accent-text);
  box-shadow: 0 6px 14px rgba(217, 141, 50, 0.14);
}

.order-lines-btn-accent:hover:not(:disabled) {
  background: var(--jy-accent-hover);
}

.order-lines-btn-outline {
  border: 1px solid rgba(22, 51, 47, 0.14);
  background: rgba(255, 255, 255, 0.9);
  color: var(--jy-text-primary);
}

.order-lines-btn-outline:hover:not(:disabled) {
  border-color: rgba(22, 51, 47, 0.22);
  background: #fff;
}

.order-lines-btn:focus-visible {
  outline: 2px solid var(--jy-focus);
  outline-offset: 2px;
  box-shadow: 0 0 0 4px rgba(79, 155, 115, 0.12);
}

.order-lines-btn:disabled {
  cursor: not-allowed;
  opacity: 0.72;
}

.order-lines-page :deep(.page-hint),
.order-lines-page :deep(.page-error) {
  margin-bottom: 8px;
  font-size: 12px;
}

.order-lines-table-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: center;
  margin-bottom: 10px;
  padding: 12px 14px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 18px;
  background: rgba(247, 250, 248, 0.78);
}

.order-lines-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  color: var(--jy-text-muted);
  font-size: 13px;
}

.order-lines-summary span {
  display: inline-flex;
  align-items: center;
  min-height: 30px;
  padding: 0 10px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.76);
}

.order-lines-summary strong {
  margin: 0 3px;
  color: var(--jy-text-primary);
}

.order-lines-table-toolbar :deep(.ledger-freeze-panel) {
  margin: 0;
  padding: 0;
  border: 0;
  background: transparent;
}

.order-lines-table-toolbar :deep(.ledger-freeze-head) {
  justify-content: flex-end;
}

.order-lines-freeze-options {
  margin: 0 0 10px;
  padding: 12px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.7);
}

.order-lines-page :deep(.ledger-table-wrap) {
  border-radius: 18px;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.order-lines-page :deep(.ledger-table thead th) {
  background: #edf3ef;
  color: #49615a;
  font-size: 12px;
  letter-spacing: 0.02em;
}

.order-lines-page :deep(.ledger-table tbody tr:hover td) {
  background: rgba(240, 247, 243, 0.7);
}

.order-lines-page :deep(.ledger-table tbody tr.order-line-focused-row td) {
  background: #e7f3ff;
  box-shadow: inset 0 1px 0 rgba(29, 111, 159, 0.24), inset 0 -1px 0 rgba(29, 111, 159, 0.24);
}

.ledger-select-cell {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  white-space: nowrap;
}

.ledger-select-cell input {
  width: 16px;
  height: 16px;
  flex: 0 0 auto;
  margin: 0;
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

.ledger-multiline-cell {
  display: inline-block;
  white-space: pre-line;
  line-height: 1.5;
}

@media (max-width: 1100px) {
  .order-lines-toolbar {
    align-items: stretch;
  }

  .order-lines-toolbar-actions {
    margin-left: 0;
    flex-wrap: wrap;
  }

  .order-lines-advanced-panel {
    width: 100%;
  }

  .order-lines-advanced-condition {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 960px) {
  .order-lines-table-toolbar {
    align-items: stretch;
    flex-direction: column;
  }
}

@media (prefers-reduced-motion: reduce) {
  .order-lines-toolbar :deep(.order-lines-btn),
  .order-lines-toolbar :deep(.order-lines-linked-filter-value input),
  .order-lines-toolbar :deep(.order-lines-linked-filter-value select) {
    transition: none;
  }
}

.entry-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(22, 51, 47, 0.08);
}

.entry-tab {
  min-height: 36px;
  padding: 0 14px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  color: var(--jy-text-muted);
  font: inherit;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background-color 0.2s ease,
    color 0.2s ease,
    box-shadow 0.2s ease;
}

.entry-tab:hover {
  border-color: rgba(22, 51, 47, 0.2);
  color: var(--jy-text-primary);
  background: #fff;
}

.entry-tab.active {
  border-color: rgba(79, 155, 115, 0.35);
  background: rgba(79, 155, 115, 0.12);
  color: var(--jy-text-primary);
  box-shadow: inset 0 0 0 1px rgba(79, 155, 115, 0.08);
}

.entry-tab:focus-visible {
  outline: 2px solid var(--jy-focus);
  outline-offset: 2px;
}

.entry-tab-panel {
  grid-column: 1 / -1;
}

.compact-form-4 {
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px 10px;
}

.compact-form-4 label {
  gap: 4px;
  font-size: 12px;
}

.compact-form-4 :deep(input),
.compact-form-4 :deep(select) {
  min-height: 34px;
  padding: 6px 10px;
  border-radius: 10px;
  font-size: 13px;
}

.compact-form-4 .span-4 {
  grid-column: span 4;
}

.compact-form-4 .span-2 {
  grid-column: span 2;
}

.entry-section-card {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px 10px;
  padding: 12px 14px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.55);
}

.entry-section-card label {
  gap: 4px;
  font-size: 12px;
}

.entry-section-card :deep(input),
.entry-section-card :deep(select) {
  min-height: 34px;
  padding: 6px 10px;
  border-radius: 10px;
  font-size: 13px;
}

.entry-section-card .span-4 {
  grid-column: span 4;
}

.entry-section-card .span-2 {
  grid-column: span 2;
}

.entry-section-title {
  grid-column: 1 / -1;
  margin: 0 0 2px;
  color: var(--jy-text-primary);
  font-size: 14px;
  font-weight: 800;
}

.entry-tab-hint {
  grid-column: 1 / -1;
  margin: 0 0 2px;
  color: var(--jy-text-muted);
  font-size: 12px;
  line-height: 1.4;
}

.entry-tab-actions {
  margin-top: 2px;
}

.field-with-action {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: stretch;
  width: 100%;
}

.field-with-action input {
  min-width: 0;
  border-top-right-radius: 0;
  border-bottom-right-radius: 0;
}

.inline-select-action {
  min-width: 52px;
  padding: 0 12px;
  border: 1px solid #2f80ed;
  border-left: 0;
  border-radius: 0 10px 10px 0;
  background: #2f80ed;
  color: #fff;
  font: inherit;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}

.inline-select-action:hover {
  background: #1f6fd6;
}

.sku-picker-modal {
  width: min(980px, calc(100vw - 32px));
}

.sku-picker-toolbar {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
  gap: 10px;
  align-items: end;
  margin-bottom: 12px;
}

.sku-picker-toolbar label {
  display: grid;
  gap: 4px;
  color: var(--jy-text-primary);
  font-size: 12px;
  font-weight: 700;
}

.sku-picker-toolbar input {
  width: 100%;
}

.sku-picker-table-wrap {
  max-height: min(520px, calc(100vh - 240px));
}

.sku-picker-table-wrap tbody tr {
  cursor: pointer;
}

.sku-picker-table-wrap tbody tr.selected td {
  background: rgba(47, 128, 237, 0.08);
}

.sku-picker-footer {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-top: 12px;
}

.compact-pagination {
  margin: 0;
}

.entry-form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 4px;
  padding-top: 12px;
  border-top: 1px solid rgba(22, 51, 47, 0.08);
}

.detail-status-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px 10px;
  align-items: end;
}

.detail-status-row label {
  display: grid;
  gap: 4px;
  font-size: 12px;
  font-weight: 700;
  color: var(--jy-text-primary);
}

.detail-status-row :deep(select) {
  min-height: 34px;
  padding: 6px 10px;
  border-radius: 10px;
  font-size: 13px;
}

.detail-status-action {
  display: flex;
  align-items: center;
  min-height: 34px;
}

.order-detail-form :deep(input),
.order-detail-form :deep(select) {
  width: 100%;
}

.order-entry-view {
  display: grid;
  gap: 16px;
}

.order-entry-card {
  margin-bottom: 0;
  padding: 14px 16px;
}

.order-entry-head h2 {
  margin: 0 0 4px;
  font-size: 22px;
}

.order-entry-head p {
  margin: 0;
  color: var(--jy-text-muted);
  font-size: 13px;
}

@media (max-width: 960px) {
  .compact-form-4,
  .entry-section-card,
  .detail-status-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .compact-form-4 .span-4,
  .entry-section-card .span-4 {
    grid-column: span 2;
  }
}

@media (max-width: 640px) {
  .compact-form-4,
  .entry-section-card,
  .detail-status-row {
    grid-template-columns: 1fr;
  }

  .compact-form-4 .span-4,
  .compact-form-4 .span-2,
  .entry-section-card .span-4,
  .entry-section-card .span-2 {
    grid-column: span 1;
  }
}

.import-errors-panel {
  margin: 10px 0 14px;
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
}

.import-errors-wrap {
  max-height: 320px;
  overflow: auto;
}

.import-errors-more {
  display: block;
  width: 100%;
  margin-top: 8px;
  padding: 8px 12px;
  border: 1px dashed rgba(22, 51, 47, 0.18);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.72);
  color: var(--jy-accent);
  cursor: pointer;
}

.import-errors-more:hover {
  background: rgba(217, 141, 50, 0.08);
}

.import-errors-modal {
  width: min(960px, calc(100vw - 32px));
  max-height: calc(100vh - 48px);
}

.import-errors-table td:last-child,
.import-error-message {
  color: #b42318;
}

.order-lines-cell-text {
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.order-lines-cell-detail-modal {
  width: min(640px, calc(100vw - 32px));
}

.order-lines-cell-detail-content {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
