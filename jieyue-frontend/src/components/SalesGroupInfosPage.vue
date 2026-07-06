<script setup>
import { onMounted, reactive, ref } from "vue";
import {
  createSalesGroupInfo,
  deleteSalesGroupInfo,
  fetchSalesGroupInfos,
  updateSalesGroupInfo,
} from "../api/salesGroupInfos";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { showConfirm } from "../lib/confirm";
import {
  formatDeliveryProfile,
  formatInvoiceProfile,
  formatLeaders,
  formatPeopleBlock,
  formToPayload,
  itemToForm,
} from "../lib/salesGroupInfoFormat";

const items = ref([]);
const loading = ref(false);
const pageError = ref("");
const formError = ref("");
const formVisible = ref(false);
const editingId = ref(null);
const submitting = ref(false);

const filters = reactive({
  companyShortName: "",
  groupLeader: "",
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const emptyForm = () => itemToForm(null);

const form = reactive(emptyForm());

function resetForm() {
  Object.assign(form, emptyForm());
  editingId.value = null;
  formError.value = "";
}

function openCreateForm() {
  resetForm();
  formVisible.value = true;
}

function openEditForm(item) {
  Object.assign(form, itemToForm(item));
  editingId.value = item.id;
  formError.value = "";
  formVisible.value = true;
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

function displayValue(value) {
  return value?.trim() ? value : "—";
}

async function loadItems() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchSalesGroupInfos({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    items.value = result.content;
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
  } catch (error) {
    pageError.value = error.message || "加载销售组信息失败";
    items.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadItems();
}

async function goToPage(page) {
  pagination.page = page;
  await loadItems();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadItems();
}

async function handleSubmit() {
  if (!form.companyShortName.trim()) {
    formError.value = "公司简称为必填项";
    return;
  }

  submitting.value = true;
  formError.value = "";
  const payload = formToPayload(form);

  try {
    if (editingId.value) {
      await updateSalesGroupInfo(editingId.value, payload);
    } else {
      await createSalesGroupInfo(payload);
    }
    closeForm();
    await loadItems();
  } catch (error) {
    formError.value = error.message || "保存销售组信息失败";
  } finally {
    submitting.value = false;
  }
}

async function handleDelete(item) {
  if (!(await showConfirm(`确定删除销售组「${item.companyShortName}」吗？`))) {
    return;
  }

  try {
    await deleteSalesGroupInfo(item.id);
    await loadItems();
  } catch (error) {
    pageError.value = error.message || "删除销售组信息失败";
  }
}

onMounted(loadItems);
</script>

<template>
  <section class="panel sales-group-infos-page" data-test="sales-group-infos-page">
    <div class="panel-head">
      <div>
        <h2>销售组信息</h2>
        <p>按 Excel 台账样式展示各销售组的公司资料、收货地址、负责人及仓库联系人。</p>
      </div>
      <button
        v-if="!formVisible"
        class="primary-action"
        data-test="sales-group-info-create-button"
        type="button"
        @click="openCreateForm"
      >
        新增销售组
      </button>
    </div>

    <div v-if="formVisible" class="customer-form-card sales-group-form-card">
      <div class="panel-head compact-head">
        <h3>{{ editingId ? "编辑销售组信息" : "新增销售组信息" }}</h3>
        <button class="ghost-action" type="button" @click="closeForm">取消</button>
      </div>

      <form data-test="sales-group-info-form" @submit.prevent="handleSubmit">
        <div class="table-wrap sales-group-excel-wrap">
          <table class="sales-group-excel-table sales-group-excel-form-table">
            <thead>
              <tr>
                <th class="col-short-name">公司简称</th>
                <th class="col-company-profile">公司资料</th>
                <th class="col-delivery-profile">收货地址</th>
                <th class="col-people">销售组负责人</th>
                <th class="col-people">销售组人员</th>
                <th class="col-warehouse">仓库/送货</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td class="col-short-name">
                  <input
                    v-model="form.companyShortName"
                    class="excel-cell-input excel-cell-input-center"
                    data-test="sales-group-info-form-short-name"
                    placeholder="JY"
                    required
                  />
                </td>
                <td class="col-company-profile">
                  <textarea
                    v-model="form.invoiceProfileText"
                    class="excel-cell-textarea"
                    data-test="sales-group-info-form-invoice-profile"
                    rows="8"
                    placeholder="抬头：公司全称&#10;税号：&#10;单位地址：&#10;电话：&#10;开户银行：&#10;银行账户："
                  />
                </td>
                <td class="col-delivery-profile">
                  <textarea
                    v-model="form.deliveryProfileText"
                    class="excel-cell-textarea"
                    data-test="sales-group-info-form-delivery-profile"
                    rows="8"
                    placeholder="收货人信息：姓名，电话：&#10;详细收货地址"
                  />
                </td>
                <td class="col-people">
                  <textarea
                    v-model="form.groupLeadersText"
                    class="excel-cell-textarea excel-cell-textarea-center"
                    data-test="sales-group-info-form-leader"
                    rows="8"
                    placeholder="每行一位负责人"
                  />
                </td>
                <td class="col-people">
                  <textarea
                    v-model="form.groupMembersText"
                    class="excel-cell-textarea excel-cell-textarea-center"
                    data-test="sales-group-info-form-members"
                    rows="8"
                    placeholder="每行一位成员"
                  />
                </td>
                <td class="col-warehouse">
                  <textarea
                    v-model="form.warehouseContact"
                    class="excel-cell-textarea excel-cell-textarea-center"
                    data-test="sales-group-info-form-warehouse"
                    rows="8"
                    placeholder="仓库/送货联系人"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

        <div class="form-actions">
          <button class="primary-action" data-test="sales-group-info-form-submit" type="submit" :disabled="submitting">
            {{ submitting ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </div>

    <template v-else>
      <form class="filters compact" @submit.prevent="handleSearch">
        <label>
          公司简称
          <input
            v-model="filters.companyShortName"
            data-test="sales-group-info-search-short-name"
            placeholder="例如 JY"
          />
        </label>
        <label>
          销售组负责人
          <input
            v-model="filters.groupLeader"
            data-test="sales-group-info-search-leader"
            placeholder="负责人姓名"
          />
        </label>
        <button class="primary-action" data-test="sales-group-info-search-submit" type="submit">查询</button>
      </form>

      <p v-if="pageError" class="page-error" role="alert">{{ pageError }}</p>
      <p v-else-if="loading" class="page-hint">正在加载销售组信息…</p>

      <div class="table-wrap sales-group-excel-wrap">
      <table class="sales-group-excel-table" data-test="sales-group-info-table">
        <thead>
          <tr>
            <th class="col-short-name">公司简称</th>
            <th class="col-company-profile">公司资料</th>
            <th class="col-delivery-profile">收货地址</th>
            <th class="col-people">销售组负责人</th>
            <th class="col-people">销售组人员</th>
            <th class="col-warehouse">仓库/送货</th>
            <th class="col-actions">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && items.length === 0">
            <td colspan="7" class="empty-row">暂无销售组信息</td>
          </tr>
          <tr v-for="item in items" :key="item.id">
            <td class="col-short-name cell-center">{{ item.companyShortName }}</td>
            <td class="col-company-profile cell-block">{{ displayValue(formatInvoiceProfile(item)) }}</td>
            <td class="col-delivery-profile cell-block">{{ displayValue(formatDeliveryProfile(item)) }}</td>
            <td class="col-people cell-block cell-center">{{ displayValue(formatLeaders(item)) }}</td>
            <td class="col-people cell-block cell-center">{{ displayValue(formatPeopleBlock(item.groupMembers)) }}</td>
            <td class="col-warehouse cell-block cell-center">{{ displayValue(item.warehouseContact) }}</td>
            <td class="col-actions">
              <div class="table-actions">
                <button
                  class="ghost-action table-action"
                  :data-test="`sales-group-info-edit-${item.id}`"
                  type="button"
                  @click="openEditForm(item)"
                >
                  编辑
                </button>
                <button
                  class="ghost-action table-action"
                  :data-test="`sales-group-info-delete-${item.id}`"
                  type="button"
                  @click="handleDelete(item)"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      </div>

      <div
        v-if="!loading && pagination.totalElements > 0"
        class="pagination"
        data-test="sales-group-infos-pagination"
      >
      <button
        class="ghost-action"
        data-test="sales-group-infos-prev-page"
        type="button"
        :disabled="pagination.page <= 0"
        @click="goToPage(pagination.page - 1)"
      >
        上一页
      </button>
      <span data-test="sales-group-infos-page-info">
        第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）
      </span>
      <label class="pagination-size">
        每页
        <select
          data-test="sales-group-infos-page-size"
          :value="pagination.size"
          @change="changePageSize(Number($event.target.value))"
        >
          <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
        </select>
      </label>
      <button
        class="ghost-action"
        data-test="sales-group-infos-next-page"
        type="button"
        :disabled="pagination.page >= pagination.totalPages - 1"
        @click="goToPage(pagination.page + 1)"
      >
        下一页
      </button>
      </div>
    </template>
  </section>
</template>

<style scoped>
.sales-group-excel-wrap {
  overflow: auto;
}

.sales-group-excel-table {
  width: 100%;
  min-width: 1180px;
  border-collapse: collapse;
  table-layout: fixed;
}

.sales-group-excel-table th,
.sales-group-excel-table td {
  border: 1px solid rgba(22, 51, 47, 0.16);
  padding: 10px 12px;
  vertical-align: top;
  font-size: 13px;
  line-height: 1.55;
}

.sales-group-excel-table thead th {
  background: #edf3ef;
  color: #49615a;
  font-size: 13px;
  font-weight: 700;
  text-align: center;
  position: sticky;
  top: 0;
  z-index: 1;
}

.sales-group-excel-table tbody tr:hover td {
  background: rgba(240, 247, 243, 0.65);
}

.col-short-name {
  width: 88px;
}

.col-company-profile {
  width: 30%;
}

.col-delivery-profile {
  width: 24%;
}

.col-people {
  width: 12%;
}

.col-warehouse {
  width: 10%;
}

.col-actions {
  width: 108px;
  text-align: center;
}

.cell-block {
  white-space: pre-line;
  word-break: break-word;
}

.cell-center {
  text-align: center;
}

.sales-group-form-card {
  margin-bottom: 18px;
}

.excel-cell-input,
.excel-cell-textarea {
  width: 100%;
  border: 0;
  background: transparent;
  color: var(--jy-text-primary);
  font: inherit;
  font-size: 13px;
  line-height: 1.55;
  resize: vertical;
}

.excel-cell-input:focus-visible,
.excel-cell-textarea:focus-visible {
  outline: 2px solid var(--jy-focus);
  outline-offset: -2px;
  border-radius: 6px;
}

.excel-cell-input-center,
.excel-cell-textarea-center {
  text-align: center;
}

.sales-group-excel-form-table td {
  padding: 0;
}

.sales-group-excel-form-table .excel-cell-input,
.sales-group-excel-form-table .excel-cell-textarea {
  min-height: 180px;
  padding: 10px 12px;
}

.sales-group-excel-form-table .excel-cell-input {
  min-height: 48px;
  text-align: center;
  font-weight: 700;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
