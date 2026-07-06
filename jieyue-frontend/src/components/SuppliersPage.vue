<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { createSupplier, deleteSuppliers, fetchSuppliers, updateSupplier } from "../api/suppliers";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { showConfirm } from "../lib/confirm";

const suppliers = ref([]);
const selectedSupplierIds = ref([]);
const loading = ref(false);
const pageError = ref("");
const formError = ref("");
const formVisible = ref(false);
const editingId = ref(null);
const submitting = ref(false);

const filters = reactive({
  name: "",
  contact: "",
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const emptyForm = () => ({
  supplierName: "",
  contactPerson: "",
  contactInfo: "",
  mainCategory: "",
  status: "ACTIVE",
  remarks: "",
});

const form = reactive(emptyForm());

const showListSection = computed(() => !formVisible.value);

const visibleSupplierIds = computed(() => suppliers.value.map((supplier) => supplier.id));

const selectedVisibleSupplierIds = computed(() => (
  selectedSupplierIds.value.filter((id) => visibleSupplierIds.value.includes(id))
));

const allVisibleSuppliersSelected = computed(() => (
  visibleSupplierIds.value.length > 0
  && visibleSupplierIds.value.every((id) => selectedSupplierIds.value.includes(id))
));

function syncSelectedSupplierIds() {
  const visibleIds = new Set(visibleSupplierIds.value);
  selectedSupplierIds.value = selectedSupplierIds.value.filter((id) => visibleIds.has(id));
}

function isSupplierSelected(id) {
  return selectedSupplierIds.value.includes(id);
}

function setSupplierSelected(id, selected) {
  if (selected) {
    if (!selectedSupplierIds.value.includes(id)) {
      selectedSupplierIds.value = [...selectedSupplierIds.value, id];
    }
    return;
  }
  selectedSupplierIds.value = selectedSupplierIds.value.filter((item) => item !== id);
}

function setAllVisibleSuppliersSelected(selected) {
  if (!selected) {
    const visibleIds = new Set(visibleSupplierIds.value);
    selectedSupplierIds.value = selectedSupplierIds.value.filter((id) => !visibleIds.has(id));
    return;
  }
  selectedSupplierIds.value = Array.from(new Set([
    ...selectedSupplierIds.value,
    ...visibleSupplierIds.value,
  ]));
}

function statusTagClass(status) {
  if (status === "ACTIVE") {
    return "green";
  }
  if (status === "PENDING") {
    return "amber";
  }
  return "gray";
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

function openEditForm(supplier) {
  editingId.value = supplier.id;
  form.supplierName = supplier.supplierName;
  form.contactPerson = supplier.contactPerson || "";
  form.contactInfo = supplier.contactInfo || "";
  form.mainCategory = supplier.mainCategory || "";
  form.status = supplier.status;
  form.remarks = supplier.remarks || "";
  formError.value = "";
  formVisible.value = true;
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

async function loadSuppliers() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchSuppliers({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    suppliers.value = result.content;
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
    syncSelectedSupplierIds();
  } catch (error) {
    pageError.value = error.message || "加载供应商列表失败";
    suppliers.value = [];
    selectedSupplierIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadSuppliers();
}

async function goToPage(page) {
  pagination.page = page;
  await loadSuppliers();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadSuppliers();
}

async function handleSubmit() {
  if (!form.supplierName.trim()) {
    formError.value = "供应商名称为必填项";
    return;
  }

  submitting.value = true;
  formError.value = "";

  const payload = {
    supplierName: form.supplierName.trim(),
    contactPerson: form.contactPerson.trim(),
    contactInfo: form.contactInfo.trim(),
    mainCategory: form.mainCategory.trim(),
    status: form.status,
    remarks: form.remarks.trim(),
  };

  try {
    if (editingId.value) {
      await updateSupplier(editingId.value, payload);
    } else {
      await createSupplier(payload);
    }
    closeForm();
    await loadSuppliers();
  } catch (error) {
    formError.value = error.message || "保存供应商失败";
  } finally {
    submitting.value = false;
  }
}

async function handleDeleteSelected() {
  const ids = selectedVisibleSupplierIds.value;
  if (!ids.length) {
    pageError.value = "请先选择要删除的供应商";
    return;
  }
  if (!(await showConfirm(`是否确认删除 ${ids.length} 条记录？`))) {
    return;
  }
  pageError.value = "";
  try {
    await deleteSuppliers(ids);
    selectedSupplierIds.value = [];
    await loadSuppliers();
  } catch (error) {
    pageError.value = error.message || "删除供应商失败";
  }
}

onMounted(loadSuppliers);
</script>

<template>
  <section class="panel" data-test="suppliers-page">
    <div class="panel-head">
      <div>
        <h2>供应商资料</h2>
        <p>维护供应商联系人、联系方式和默认采购信息。</p>
      </div>
      <button class="primary-action" data-test="supplier-create-button" type="button" @click="openCreateForm">
        新增供应商
      </button>
    </div>

    <form v-if="showListSection" class="filters compact" @submit.prevent="handleSearch">
      <label>
        供应商
        <input v-model="filters.name" data-test="supplier-search-name" placeholder="供应商名称" />
      </label>
      <label>
        联系人
        <input v-model="filters.contact" data-test="supplier-search-contact" placeholder="联系人" />
      </label>
      <button class="primary-action" data-test="supplier-search-submit" type="submit">查询</button>
      <button
        class="ghost-action danger-action"
        data-test="supplier-delete-selected"
        type="button"
        :disabled="selectedVisibleSupplierIds.length === 0"
        @click="handleDeleteSelected"
      >
        删除选中({{ selectedVisibleSupplierIds.length }})
      </button>
    </form>

    <p v-if="showListSection && pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="showListSection && loading" class="page-hint">正在加载供应商资料…</p>

    <div v-if="formVisible" class="customer-form-card">
      <div class="panel-head compact-head">
        <h3>{{ editingId ? "编辑供应商" : "新增供应商" }}</h3>
        <button class="ghost-action" type="button" @click="closeForm">取消</button>
      </div>

      <form class="customer-form" data-test="supplier-form" @submit.prevent="handleSubmit">
        <label>
          供应商名称
          <input v-model="form.supplierName" data-test="supplier-form-name" placeholder="供应商名称" />
        </label>
        <label>
          联系人
          <input v-model="form.contactPerson" data-test="supplier-form-contact" placeholder="联系人" />
        </label>
        <label>
          联系方式
          <input v-model="form.contactInfo" data-test="supplier-form-contact-info" placeholder="电话或邮箱" />
        </label>
        <label>
          主营品类
          <input v-model="form.mainCategory" data-test="supplier-form-category" placeholder="主营品类" />
        </label>
        <label>
          合作状态
          <select v-model="form.status" data-test="supplier-form-status">
            <option value="ACTIVE">正常</option>
            <option value="PENDING">待确认</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label class="span-2">
          备注
          <input v-model="form.remarks" data-test="supplier-form-remarks" placeholder="备注" />
        </label>

        <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

        <div class="form-actions span-2">
          <button class="primary-action" data-test="supplier-form-submit" type="submit" :disabled="submitting">
            {{ submitting ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="showListSection" class="table-wrap">
      <table data-test="supplier-table">
        <thead>
          <tr>
            <th class="select-column">
              <span class="select-heading">选择</span>
              <input
                data-test="supplier-select-all"
                type="checkbox"
                :checked="allVisibleSuppliersSelected"
                :disabled="suppliers.length === 0"
                @change="setAllVisibleSuppliersSelected($event.target.checked)"
              />
            </th>
            <th>供应商</th>
            <th>联系人</th>
            <th>联系方式</th>
            <th>主营品类</th>
            <th>合作状态</th>
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && suppliers.length === 0">
            <td colspan="8" class="empty-row">暂无供应商资料</td>
          </tr>
          <tr v-for="supplier in suppliers" :key="supplier.id">
            <td class="select-column">
              <input
                :data-test="`supplier-select-${supplier.id}`"
                type="checkbox"
                :checked="isSupplierSelected(supplier.id)"
                @change="setSupplierSelected(supplier.id, $event.target.checked)"
              />
            </td>
            <td>{{ supplier.supplierName }}</td>
            <td>{{ supplier.contactPerson || "—" }}</td>
            <td>{{ supplier.contactInfo || "—" }}</td>
            <td>{{ supplier.mainCategory || "—" }}</td>
            <td>
              <span class="tag" :class="statusTagClass(supplier.status)">
                {{ supplier.statusLabel }}
              </span>
            </td>
            <td>{{ supplier.remarks || "—" }}</td>
            <td>
              <button
                class="ghost-action table-action"
                :data-test="`supplier-edit-${supplier.id}`"
                type="button"
                @click="openEditForm(supplier)"
              >
                编辑
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="showListSection && !loading && pagination.totalElements > 0" class="pagination" data-test="suppliers-pagination">
      <button
        class="ghost-action"
        data-test="suppliers-prev-page"
        type="button"
        :disabled="pagination.page <= 0"
        @click="goToPage(pagination.page - 1)"
      >
        上一页
      </button>
      <span data-test="suppliers-page-info">
        第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）
      </span>
      <label class="pagination-size">
        每页
        <select
          data-test="suppliers-page-size"
          :value="pagination.size"
          @change="changePageSize(Number($event.target.value))"
        >
          <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
        </select>
      </label>
      <button
        class="ghost-action"
        data-test="suppliers-next-page"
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
