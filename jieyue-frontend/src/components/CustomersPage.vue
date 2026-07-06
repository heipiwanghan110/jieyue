<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { createCustomer, deleteCustomers, fetchCustomers, updateCustomer } from "../api/customers";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { showConfirm } from "../lib/confirm";

const customers = ref([]);
const selectedCustomerIds = ref([]);
const loading = ref(false);
const pageError = ref("");
const formError = ref("");
const formVisible = ref(false);
const editingId = ref(null);
const submitting = ref(false);

const filters = reactive({
  name: "",
  code: "",
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const emptyForm = () => ({
  customerCode: "",
  customerName: "",
  aliasesText: "",
  department: "",
  orderer: "",
  procurementContact: "",
  contactAddress: "",
  contactPerson: "",
  status: "ACTIVE",
  remarks: "",
});

const form = reactive(emptyForm());

const showListSection = computed(() => !formVisible.value);

const visibleCustomerIds = computed(() => customers.value.map((customer) => customer.id));

const selectedVisibleCustomerIds = computed(() => (
  selectedCustomerIds.value.filter((id) => visibleCustomerIds.value.includes(id))
));

const allVisibleCustomersSelected = computed(() => (
  visibleCustomerIds.value.length > 0
  && visibleCustomerIds.value.every((id) => selectedCustomerIds.value.includes(id))
));

function syncSelectedCustomerIds() {
  const visibleIds = new Set(visibleCustomerIds.value);
  selectedCustomerIds.value = selectedCustomerIds.value.filter((id) => visibleIds.has(id));
}

function isCustomerSelected(id) {
  return selectedCustomerIds.value.includes(id);
}

function setCustomerSelected(id, selected) {
  if (selected) {
    if (!selectedCustomerIds.value.includes(id)) {
      selectedCustomerIds.value = [...selectedCustomerIds.value, id];
    }
    return;
  }
  selectedCustomerIds.value = selectedCustomerIds.value.filter((item) => item !== id);
}

function setAllVisibleCustomersSelected(selected) {
  if (!selected) {
    const visibleIds = new Set(visibleCustomerIds.value);
    selectedCustomerIds.value = selectedCustomerIds.value.filter((id) => !visibleIds.has(id));
    return;
  }
  selectedCustomerIds.value = Array.from(new Set([
    ...selectedCustomerIds.value,
    ...visibleCustomerIds.value,
  ]));
}

function parseAliases(text) {
  if (!text.trim()) {
    return [];
  }
  return text
    .split(/[,，]/)
    .map((item) => item.trim())
    .filter(Boolean);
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

function openEditForm(customer) {
  editingId.value = customer.id;
  form.customerCode = customer.customerCode;
  form.customerName = customer.customerName;
  form.aliasesText = customer.aliases.join("，");
  form.department = customer.department || "";
  form.orderer = customer.orderer || "";
  form.procurementContact = customer.procurementContact || "";
  form.contactAddress = customer.contactAddress || "";
  form.contactPerson = customer.contactPerson || "";
  form.status = customer.status;
  form.remarks = customer.remarks || "";
  formError.value = "";
  formVisible.value = true;
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

async function loadCustomers() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchCustomers({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    customers.value = result.content;
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
    syncSelectedCustomerIds();
  } catch (error) {
    pageError.value = error.message || "加载客户列表失败";
    customers.value = [];
    selectedCustomerIds.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadCustomers();
}

async function goToPage(page) {
  pagination.page = page;
  await loadCustomers();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadCustomers();
}

async function handleSubmit() {
  if (!form.customerCode.trim() || !form.customerName.trim()) {
    formError.value = "客户编号和客户名称为必填项";
    return;
  }

  submitting.value = true;
  formError.value = "";

  const payload = {
    customerCode: form.customerCode.trim(),
    customerName: form.customerName.trim(),
    aliases: parseAliases(form.aliasesText),
    department: form.department.trim(),
    orderer: form.orderer.trim(),
    procurementContact: form.procurementContact.trim(),
    contactAddress: form.contactAddress.trim(),
    contactPerson: form.contactPerson.trim(),
    status: form.status,
    remarks: form.remarks.trim(),
  };

  try {
    if (editingId.value) {
      await updateCustomer(editingId.value, payload);
    } else {
      await createCustomer(payload);
    }
    closeForm();
    await loadCustomers();
  } catch (error) {
    formError.value = error.message || "保存客户失败";
  } finally {
    submitting.value = false;
  }
}

async function handleDeleteSelected() {
  const ids = selectedVisibleCustomerIds.value;
  if (!ids.length) {
    pageError.value = "请先选择要删除的客户";
    return;
  }
  if (!(await showConfirm(`是否确认删除 ${ids.length} 条记录？`))) {
    return;
  }
  pageError.value = "";
  try {
    await deleteCustomers(ids);
    selectedCustomerIds.value = [];
    await loadCustomers();
  } catch (error) {
    pageError.value = error.message || "删除客户失败";
  }
}

onMounted(loadCustomers);
</script>

<template>
  <section class="panel" data-test="customers-page">
    <div class="panel-head">
      <div>
        <h2>客户基础资料</h2>
        <p>维护客户、客户部门、客户订购人和客户采购联系人。</p>
      </div>
      <button class="primary-action" data-test="customer-create-button" type="button" @click="openCreateForm">
        新增客户
      </button>
    </div>

    <form v-if="showListSection" class="filters compact" @submit.prevent="handleSearch">
      <label>
        客户名称
        <input
          v-model="filters.name"
          data-test="customer-search-name"
          placeholder="客户名称"
        />
      </label>
      <label>
        客户编号
        <input
          v-model="filters.code"
          data-test="customer-search-code"
          placeholder="客户编号"
        />
      </label>
      <button class="primary-action" data-test="customer-search-submit" type="submit">查询</button>
      <button
        class="ghost-action danger-action"
        data-test="customer-delete-selected"
        type="button"
        :disabled="selectedVisibleCustomerIds.length === 0"
        @click="handleDeleteSelected"
      >
        删除选中({{ selectedVisibleCustomerIds.length }})
      </button>
    </form>

    <p v-if="showListSection && pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="showListSection && loading" class="page-hint">正在加载客户资料…</p>

    <div v-if="formVisible" class="customer-form-card">
      <div class="panel-head compact-head">
        <h3>{{ editingId ? "编辑客户" : "新增客户" }}</h3>
        <button class="ghost-action" type="button" @click="closeForm">取消</button>
      </div>

      <form class="customer-form" data-test="customer-form" @submit.prevent="handleSubmit">
        <label>
          客户编号
          <input
            v-model="form.customerCode"
            data-test="customer-form-code"
            placeholder="例如 S000017506"
            :readonly="Boolean(editingId)"
          />
        </label>
        <label>
          客户名称
          <input v-model="form.customerName" data-test="customer-form-name" placeholder="客户名称" />
        </label>
        <label class="span-2">
          客户别名
          <input
            v-model="form.aliasesText"
            data-test="customer-form-aliases"
            placeholder="多个别名用逗号分隔，用于导入匹配"
          />
        </label>
        <label>
          客户部门
          <input v-model="form.department" data-test="customer-form-department" placeholder="客户部门" />
        </label>
        <label>
          客户订购人
          <input v-model="form.orderer" data-test="customer-form-orderer" placeholder="订购人" />
        </label>
        <label>
          客户采购
          <input
            v-model="form.procurementContact"
            data-test="customer-form-procurement"
            placeholder="采购联系人"
          />
        </label>
        <label>
          联系地址
          <input
            v-model="form.contactAddress"
            data-test="customer-form-contact-address"
            placeholder="联系地址"
          />
        </label>
        <label>
          联系人
          <input v-model="form.contactPerson" data-test="customer-form-contact-person" placeholder="联系人" />
        </label>
        <label>
          状态
          <select v-model="form.status" data-test="customer-form-status">
            <option value="ACTIVE">正常</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label class="span-2">
          备注
          <input v-model="form.remarks" data-test="customer-form-remarks" placeholder="备注" />
        </label>

        <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

        <div class="form-actions span-2">
          <button class="primary-action" data-test="customer-form-submit" type="submit" :disabled="submitting">
            {{ submitting ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="showListSection" class="table-wrap">
      <table data-test="customer-table">
        <thead>
          <tr>
            <th class="select-column">
              <span class="select-heading">选择</span>
              <input
                data-test="customer-select-all"
                type="checkbox"
                :checked="allVisibleCustomersSelected"
                :disabled="customers.length === 0"
                @change="setAllVisibleCustomersSelected($event.target.checked)"
              />
            </th>
            <th>客户编号</th>
            <th>客户名称</th>
            <th>客户别名</th>
            <th>客户部门</th>
            <th>客户订购人</th>
            <th>客户采购</th>
            <th>联系地址</th>
            <th>联系人</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && customers.length === 0">
            <td colspan="10" class="empty-row">暂无客户资料</td>
          </tr>
          <tr v-for="customer in customers" :key="customer.id">
            <td class="select-column">
              <input
                :data-test="`customer-select-${customer.id}`"
                type="checkbox"
                :checked="isCustomerSelected(customer.id)"
                @change="setCustomerSelected(customer.id, $event.target.checked)"
              />
            </td>
            <td>{{ customer.customerCode }}</td>
            <td>{{ customer.customerName }}</td>
            <td>{{ customer.aliases.join("，") || "—" }}</td>
            <td>{{ customer.department || "—" }}</td>
            <td>{{ customer.orderer || "—" }}</td>
            <td>{{ customer.procurementContact || "—" }}</td>
            <td>{{ customer.contactAddress || "—" }}</td>
            <td>{{ customer.contactPerson || "—" }}</td>
            <td>
              <span class="tag" :class="customer.status === 'ACTIVE' ? 'green' : 'gray'">
                {{ customer.statusLabel }}
              </span>
            </td>
            <td>
              <button
                class="ghost-action table-action"
                :data-test="`customer-edit-${customer.id}`"
                type="button"
                @click="openEditForm(customer)"
              >
                编辑
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="showListSection && !loading && pagination.totalElements > 0" class="pagination" data-test="customers-pagination">
      <button
        class="ghost-action"
        data-test="customers-prev-page"
        type="button"
        :disabled="pagination.page <= 0"
        @click="goToPage(pagination.page - 1)"
      >
        上一页
      </button>
      <span data-test="customers-page-info">
        第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）
      </span>
      <label class="pagination-size">
        每页
        <select
          data-test="customers-page-size"
          :value="pagination.size"
          @change="changePageSize(Number($event.target.value))"
        >
          <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
        </select>
      </label>
      <button
        class="ghost-action"
        data-test="customers-next-page"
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
