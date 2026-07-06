<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import {
  createSalesGroupPerson,
  deleteSalesGroupPeople,
  fetchSalesGroupPeople,
  updateSalesGroupPerson,
} from "../api/salesGroupPeople";
import { fetchSalesGroupInfos } from "../api/salesGroupInfos";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { showConfirm } from "../lib/confirm";

const records = ref([]);
const salesGroupInfos = ref([]);
const selectedIds = ref([]);
const loading = ref(false);
const pageError = ref("");
const formError = ref("");
const formVisible = ref(false);
const editingId = ref(null);
const submitting = ref(false);

const filters = reactive({
  salesGroup: "",
  personName: "",
});

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const emptyForm = () => ({
  salesGroup: "",
  personName: "",
  phone: "",
  salary: "",
  rent: "",
  taxAmount: "",
  otherExpense: "",
});

const form = reactive(emptyForm());
const showListSection = computed(() => !formVisible.value);
const salesGroupOptions = computed(() => salesGroupInfos.value
  .map((item) => item.companyShortName)
  .filter(Boolean));
const formPersonOptions = computed(() => personOptionsForGroup(form.salesGroup, form.personName));
const filterPersonOptions = computed(() => personOptionsForGroup(filters.salesGroup, filters.personName));
const visibleIds = computed(() => records.value.map((record) => record.id));
const selectedVisibleIds = computed(() => selectedIds.value.filter((id) => visibleIds.value.includes(id)));
const allVisibleSelected = computed(() => (
  visibleIds.value.length > 0 && visibleIds.value.every((id) => selectedIds.value.includes(id))
));

function resetForm() {
  Object.assign(form, emptyForm());
  editingId.value = null;
  formError.value = "";
}

function openCreateForm() {
  resetForm();
  form.salesGroup = salesGroupOptions.value[0] || "";
  formVisible.value = true;
}

function openEditForm(record) {
  editingId.value = record.id;
  Object.assign(form, {
    salesGroup: record.salesGroup || "",
    personName: record.personName || "",
    phone: record.phone || "",
    salary: record.salary ?? "",
    rent: record.rent ?? "",
    taxAmount: record.taxAmount ?? "",
    otherExpense: record.otherExpense ?? "",
  });
  formError.value = "";
  formVisible.value = true;
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

function splitPeople(value) {
  if (!value) {
    return [];
  }
  if (Array.isArray(value)) {
    return value.flatMap(splitPeople);
  }
  return String(value)
    .split(/[\r\n,，、/]+/)
    .map((item) => item.trim())
    .filter(Boolean);
}

function personOptionsForGroup(salesGroup, currentName = "") {
  const group = salesGroupInfos.value.find((item) => item.companyShortName === salesGroup);
  const names = new Set();
  if (group) {
    splitPeople(group.groupLeader).forEach((name) => names.add(name));
    splitPeople(group.groupMembers).forEach((name) => names.add(name));
    splitPeople(group.warehouseContact).forEach((name) => names.add(name));
  }
  if (currentName?.trim()) {
    names.add(currentName.trim());
  }
  return Array.from(names);
}

function handleFormSalesGroupChange() {
  form.personName = "";
}

function handleFilterSalesGroupChange() {
  filters.personName = "";
}

function parseOptionalNumber(value) {
  if (value === "" || value == null) {
    return null;
  }
  return Number(value);
}

function hasExpenseValue() {
  return [form.salary, form.rent, form.taxAmount, form.otherExpense]
    .some((value) => value !== "" && value != null);
}

function buildPayload() {
  return {
    salesGroup: form.salesGroup.trim(),
    personName: form.personName.trim(),
    phone: form.phone.trim(),
    salary: parseOptionalNumber(form.salary),
    rent: parseOptionalNumber(form.rent),
    taxAmount: parseOptionalNumber(form.taxAmount),
    otherExpense: parseOptionalNumber(form.otherExpense),
  };
}

function validateForm() {
  if (!form.salesGroup.trim()) {
    return "请选择销售组";
  }
  if (!form.personName.trim()) {
    return "人员姓名不能为空";
  }
  if (!hasExpenseValue()) {
    return "工资、房租、税赋金额、其他支出必须至少填写一项";
  }
  return "";
}

async function findDuplicatePersonInOtherGroup() {
  const personName = form.personName.trim();
  const salesGroup = form.salesGroup.trim();
  if (!personName || !salesGroup) {
    return "";
  }
  try {
    const result = await fetchSalesGroupPeople({ personName, page: 0, size: 1000 });
    const conflict = (result.content || []).find((record) => (
      record.id !== editingId.value
      && (record.personName || "").trim() === personName
      && (record.salesGroup || "").trim() !== salesGroup
    ));
    if (conflict) {
      return `${personName} 已在 ${conflict.salesGroup} 销售组录入，不能重复录入`;
    }
  } catch {
    return "";
  }
  return "";
}

function formatAmount(value) {
  if (value == null || value === "") {
    return "";
  }
  return Number(value).toLocaleString("zh-CN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function syncSelectedIds() {
  const visible = new Set(visibleIds.value);
  selectedIds.value = selectedIds.value.filter((id) => visible.has(id));
}

function setSelected(id, selected) {
  if (selected) {
    selectedIds.value = Array.from(new Set([...selectedIds.value, id]));
    return;
  }
  selectedIds.value = selectedIds.value.filter((item) => item !== id);
}

function setAllVisibleSelected(selected) {
  if (!selected) {
    const visible = new Set(visibleIds.value);
    selectedIds.value = selectedIds.value.filter((id) => !visible.has(id));
    return;
  }
  selectedIds.value = Array.from(new Set([...selectedIds.value, ...visibleIds.value]));
}

async function loadSalesGroups() {
  try {
    const result = await fetchSalesGroupInfos({ page: 0, size: 200 });
    salesGroupInfos.value = result.content || [];
  } catch {
    salesGroupInfos.value = [];
  }
}

async function loadRecords() {
  loading.value = true;
  pageError.value = "";
  try {
    const result = await fetchSalesGroupPeople({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    records.value = result.content || [];
    pagination.page = result.page ?? 0;
    pagination.size = result.size ?? DEFAULT_PAGE_SIZE;
    pagination.totalPages = result.totalPages ?? 0;
    pagination.totalElements = result.totalElements ?? 0;
    syncSelectedIds();
  } catch (error) {
    pageError.value = error.message || "加载销售组人员信息失败";
    records.value = [];
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadRecords();
}

function resetSearch() {
  filters.salesGroup = "";
  filters.personName = "";
  handleSearch();
}

async function handleSubmit() {
  const error = validateForm();
  if (error) {
    formError.value = error;
    return;
  }
  const duplicateError = await findDuplicatePersonInOtherGroup();
  if (duplicateError) {
    formError.value = duplicateError;
    return;
  }
  submitting.value = true;
  formError.value = "";
  try {
    const payload = buildPayload();
    if (editingId.value) {
      await updateSalesGroupPerson(editingId.value, payload);
    } else {
      await createSalesGroupPerson(payload);
    }
    closeForm();
    await loadRecords();
  } catch (error) {
    formError.value = error.message || "保存销售组人员信息失败";
  } finally {
    submitting.value = false;
  }
}

async function handleDeleteSelected() {
  const ids = selectedVisibleIds.value;
  if (!ids.length) {
    pageError.value = "请选择要删除的数据";
    return;
  }
  if (!(await showConfirm(`确定删除选中的 ${ids.length} 条记录吗？`))) {
    return;
  }
  pageError.value = "";
  try {
    await deleteSalesGroupPeople(ids);
    selectedIds.value = [];
    await loadRecords();
  } catch (error) {
    pageError.value = error.message || "删除销售组人员信息失败";
  }
}

async function goToPage(page) {
  pagination.page = page;
  await loadRecords();
}

async function changePageSize(size) {
  pagination.page = 0;
  pagination.size = size;
  await loadRecords();
}

onMounted(async () => {
  await Promise.all([loadSalesGroups(), loadRecords()]);
});
</script>

<template>
  <section class="panel" data-test="sales-group-people-page">
    <div class="panel-head">
      <div>
        <h2>销售组人员信息</h2>
        <p>维护销售组人员、联系方式及工资房租等支出信息。</p>
      </div>
      <button class="primary-action" type="button" data-test="sales-group-person-create" @click="openCreateForm">
        录入
      </button>
    </div>

    <form v-if="showListSection" class="filters compact" @submit.prevent="handleSearch">
      <label>
        销售组
        <select
          v-model="filters.salesGroup"
          data-test="sales-group-person-search-group"
          @change="handleFilterSalesGroupChange"
        >
          <option value="">全部</option>
          <option v-for="group in salesGroupOptions" :key="group" :value="group">{{ group }}</option>
        </select>
      </label>
      <label>
        人员姓名
        <select
          v-if="filters.salesGroup"
          v-model="filters.personName"
          data-test="sales-group-person-search-name"
        >
          <option value="">全部</option>
          <option v-for="name in filterPersonOptions" :key="name" :value="name">{{ name }}</option>
        </select>
        <input
          v-else
          v-model="filters.personName"
          data-test="sales-group-person-search-name"
          placeholder="人员姓名"
        />
      </label>
      <button class="primary-action" type="submit" data-test="sales-group-person-search-submit">查询</button>
      <button class="ghost-action" type="button" @click="resetSearch">重置</button>
      <button
        class="ghost-action danger-action"
        type="button"
        data-test="sales-group-person-delete-selected"
        :disabled="selectedVisibleIds.length === 0"
        @click="handleDeleteSelected"
      >
        删除({{ selectedVisibleIds.length }})
      </button>
    </form>

    <p v-if="showListSection && pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="showListSection && loading" class="page-hint">正在加载销售组人员信息...</p>

    <div v-if="formVisible" class="customer-form-card">
      <div class="panel-head compact-head">
        <h3>{{ editingId ? "编辑销售组人员信息" : "录入销售组人员信息" }}</h3>
        <button class="ghost-action" type="button" @click="closeForm">取消</button>
      </div>
      <form class="customer-form" data-test="sales-group-person-form" @submit.prevent="handleSubmit">
        <label>
          销售组
          <select
            v-model="form.salesGroup"
            data-test="sales-group-person-form-group"
            @change="handleFormSalesGroupChange"
          >
            <option value="">请选择销售组</option>
            <option v-for="group in salesGroupOptions" :key="group" :value="group">{{ group }}</option>
          </select>
        </label>
        <label>
          人员姓名
          <select
            v-model="form.personName"
            data-test="sales-group-person-form-name"
            :disabled="!form.salesGroup"
          >
            <option value="">请选择人员姓名</option>
            <option v-for="name in formPersonOptions" :key="name" :value="name">{{ name }}</option>
          </select>
        </label>
        <label>
          联系电话
          <input v-model="form.phone" data-test="sales-group-person-form-phone" placeholder="联系电话" />
        </label>
        <label>
          工资
          <input v-model="form.salary" data-test="sales-group-person-form-salary" type="number" min="0" step="0.01" />
        </label>
        <label>
          房租
          <input v-model="form.rent" data-test="sales-group-person-form-rent" type="number" min="0" step="0.01" />
        </label>
        <label>
          税赋金额
          <input v-model="form.taxAmount" data-test="sales-group-person-form-tax" type="number" min="0" step="0.01" />
        </label>
        <label>
          其他支出
          <input v-model="form.otherExpense" data-test="sales-group-person-form-other" type="number" min="0" step="0.01" />
        </label>

        <p v-if="formError" class="form-error span-2" role="alert">{{ formError }}</p>

        <div class="form-actions span-2">
          <button class="primary-action" type="submit" data-test="sales-group-person-form-submit" :disabled="submitting">
            {{ submitting ? "保存中..." : "保存" }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="showListSection" class="table-wrap">
      <table data-test="sales-group-person-table">
        <thead>
          <tr>
            <th class="select-column">
              <span class="select-heading">选择</span>
              <input
                type="checkbox"
                data-test="sales-group-person-select-all"
                :checked="allVisibleSelected"
                :disabled="records.length === 0"
                @change="setAllVisibleSelected($event.target.checked)"
              />
            </th>
            <th>销售组</th>
            <th>人员姓名</th>
            <th>联系电话</th>
            <th>工资</th>
            <th>房租</th>
            <th>税赋金额</th>
            <th>其他支出</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && records.length === 0">
            <td colspan="9" class="empty-row">暂无销售组人员信息</td>
          </tr>
          <tr v-for="record in records" :key="record.id">
            <td class="select-column">
              <input
                type="checkbox"
                :data-test="`sales-group-person-select-${record.id}`"
                :checked="selectedIds.includes(record.id)"
                @change="setSelected(record.id, $event.target.checked)"
              />
            </td>
            <td>{{ record.salesGroup }}</td>
            <td>{{ record.personName }}</td>
            <td>{{ record.phone || "—" }}</td>
            <td>{{ formatAmount(record.salary) }}</td>
            <td>{{ formatAmount(record.rent) }}</td>
            <td>{{ formatAmount(record.taxAmount) }}</td>
            <td>{{ formatAmount(record.otherExpense) }}</td>
            <td>
              <button
                class="ghost-action table-action"
                type="button"
                :data-test="`sales-group-person-edit-${record.id}`"
                @click="openEditForm(record)"
              >
                编辑
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="showListSection && !loading && pagination.totalElements > 0" class="pagination">
      <button class="ghost-action" type="button" :disabled="pagination.page <= 0" @click="goToPage(pagination.page - 1)">
        上一页
      </button>
      <span>第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）</span>
      <label class="pagination-size">
        每页
        <select :value="pagination.size" @change="changePageSize(Number($event.target.value))">
          <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
        </select>
      </label>
      <button
        class="ghost-action"
        type="button"
        :disabled="pagination.page >= pagination.totalPages - 1"
        @click="goToPage(pagination.page + 1)"
      >
        下一页
      </button>
    </div>
  </section>
</template>

<style scoped>
.select-column {
  width: 64px;
  text-align: center;
}

.select-heading {
  display: block;
  margin-bottom: 4px;
  font-size: 12px;
  color: var(--jy-text-muted);
}

.danger-action {
  border-color: #fecaca;
  color: #b91c1c;
}
</style>
