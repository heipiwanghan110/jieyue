<script setup>
import { onMounted, reactive, ref } from "vue";
import {
  fetchOperationLogFilterOptions,
  fetchOperationLogs,
} from "../api/operationLogs";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";

const logs = ref([]);
const loading = ref(false);
const pageError = ref("");
const moduleOptions = ref([{ value: "", label: "全部模块" }]);
const actionOptions = ref([{ value: "", label: "全部操作" }]);

const filters = reactive({
  entityType: "",
  operatorName: "",
  action: "",
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

function formatDateTime(value) {
  if (!value) {
    return "—";
  }
  return String(value).replace("T", " ").slice(0, 19);
}

function formatChange(log) {
  if (log.oldValue && log.newValue) {
    return `${log.oldValue} → ${log.newValue}`;
  }
  if (log.newValue) {
    return log.newValue;
  }
  if (log.oldValue) {
    return log.oldValue;
  }
  return "—";
}

async function loadFilterOptions() {
  try {
    const options = await fetchOperationLogFilterOptions();
    moduleOptions.value = options.moduleOptions;
    actionOptions.value = options.actionOptions;
  } catch {
    moduleOptions.value = [{ value: "", label: "全部模块" }];
    actionOptions.value = [{ value: "", label: "全部操作" }];
  }
}

async function loadLogs() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchOperationLogs({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    logs.value = result.content;
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
  } catch (error) {
    pageError.value = error.message || "加载操作日志失败";
    logs.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadLogs();
}

async function resetFilters() {
  filters.entityType = "";
  filters.action = "";
  filters.operatorName = "";
  pagination.page = 0;
  await loadLogs();
}

async function goToPage(page) {
  pagination.page = page;
  await loadLogs();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadLogs();
}

onMounted(async () => {
  await loadFilterOptions();
  await loadLogs();
});
</script>

<template>
  <section class="panel" data-test="operation-logs-page">
    <div class="panel-head">
      <div>
        <h2>操作日志</h2>
        <p>记录系统中的导入、新增、编辑、状态变更等操作，便于审计与追溯。</p>
      </div>
    </div>

    <form class="operation-logs-toolbar" data-test="operation-logs-filters" @submit.prevent="handleSearch">
      <div class="operation-logs-toolbar-filters">
        <label class="operation-logs-field">
          <span class="operation-logs-field-label">模块</span>
          <select v-model="filters.entityType" data-test="operation-logs-entity-filter">
            <option v-for="option in moduleOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <label class="operation-logs-field">
          <span class="operation-logs-field-label">操作类型</span>
          <select v-model="filters.action" data-test="operation-logs-action-filter">
            <option v-for="option in actionOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
        <label class="operation-logs-field operation-logs-field-wide">
          <span class="operation-logs-field-label">操作人</span>
          <input
            v-model="filters.operatorName"
            data-test="operation-logs-operator-filter"
            placeholder="输入操作人姓名"
          />
        </label>
        <button
          class="operation-logs-btn operation-logs-btn-accent operation-logs-filter-btn"
          data-test="operation-logs-search-button"
          type="submit"
        >
          查询
        </button>
        <button
          class="operation-logs-btn operation-logs-btn-outline operation-logs-filter-btn"
          data-test="operation-logs-reset-button"
          type="button"
          @click="resetFilters"
        >
          重置
        </button>
      </div>
    </form>

    <p v-if="pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="loading" class="page-hint">正在加载操作日志…</p>

    <div class="table-wrap">
      <table data-test="operation-logs-table">
        <thead>
          <tr>
            <th>时间</th>
            <th>操作人</th>
            <th>模块</th>
            <th>对象ID</th>
            <th>操作</th>
            <th>变更内容</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && logs.length === 0">
            <td colspan="6" class="empty-row">暂无操作日志</td>
          </tr>
          <tr v-for="log in logs" :key="log.id">
            <td>{{ formatDateTime(log.createdAt) }}</td>
            <td>{{ log.operatorName || "—" }}</td>
            <td>{{ log.entityTypeLabel || log.entityType || "—" }}</td>
            <td>{{ log.entityId ?? "—" }}</td>
            <td>{{ log.actionLabel || log.fieldName || "—" }}</td>
            <td>{{ formatChange(log) }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="pagination.totalPages > 1" class="pagination">
      <button
        class="ghost-action"
        data-test="operation-logs-prev-page"
        type="button"
        :disabled="pagination.page <= 0"
        @click="goToPage(pagination.page - 1)"
      >
        上一页
      </button>
      <span data-test="operation-logs-page-info">
        第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页，共 {{ pagination.totalElements }} 条
      </span>
      <button
        class="ghost-action"
        data-test="operation-logs-next-page"
        type="button"
        :disabled="pagination.page >= pagination.totalPages - 1"
        @click="goToPage(pagination.page + 1)"
      >
        下一页
      </button>
      <label class="pagination-size">
        每页
        <select
          :value="pagination.size"
          data-test="operation-logs-page-size"
          @change="changePageSize(Number($event.target.value))"
        >
          <option v-for="size in pageSizeOptions" :key="size" :value="size">{{ size }}</option>
        </select>
      </label>
    </div>
  </section>
</template>

<style scoped>
.operation-logs-toolbar {
  margin-bottom: 16px;
  padding: 14px 16px;
  border: 1px solid rgba(22, 51, 47, 0.08);
  border-radius: 16px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.94), rgba(247, 250, 246, 0.78)),
    radial-gradient(circle at top right, rgba(79, 155, 115, 0.06), transparent 42%);
}

.operation-logs-toolbar-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 10px;
}

.operation-logs-field {
  display: grid;
  gap: 4px;
  flex: 0 1 168px;
  min-width: 132px;
  max-width: 168px;
}

.operation-logs-field-wide {
  flex: 1 1 200px;
  max-width: 240px;
}

.operation-logs-field-label {
  font-size: 12px;
  font-weight: 700;
  color: var(--jy-text-primary);
  line-height: 1.2;
}

.operation-logs-field :deep(input),
.operation-logs-field :deep(select) {
  width: 100%;
  height: 38px;
  padding: 0 12px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--jy-text-primary);
  font: inherit;
  font-size: 14px;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    background-color 0.2s ease;
}

.operation-logs-field :deep(input::placeholder) {
  color: var(--jy-text-muted);
}

.operation-logs-field :deep(input:focus-visible),
.operation-logs-field :deep(select:focus-visible) {
  outline: 2px solid var(--jy-focus);
  outline-offset: 2px;
  border-color: var(--jy-focus);
  background: #fff;
  box-shadow: 0 0 0 4px rgba(79, 155, 115, 0.12);
}

.operation-logs-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 38px;
  height: 38px;
  padding: 0 16px;
  border-radius: 14px;
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background-color 0.2s ease,
    box-shadow 0.2s ease,
    color 0.2s ease;
}

.operation-logs-filter-btn {
  flex: 0 0 auto;
  min-width: 72px;
}

.operation-logs-btn-accent {
  border: 0;
  background: var(--jy-accent);
  color: var(--jy-accent-text);
  box-shadow: 0 6px 14px rgba(217, 141, 50, 0.14);
}

.operation-logs-btn-accent:hover:not(:disabled) {
  background: var(--jy-accent-hover);
}

.operation-logs-btn-outline {
  border: 1px solid rgba(22, 51, 47, 0.14);
  background: rgba(255, 255, 255, 0.9);
  color: var(--jy-text-primary);
}

.operation-logs-btn-outline:hover:not(:disabled) {
  border-color: rgba(22, 51, 47, 0.22);
  background: #fff;
}

.operation-logs-btn:focus-visible {
  outline: 2px solid var(--jy-focus);
  outline-offset: 2px;
  box-shadow: 0 0 0 4px rgba(79, 155, 115, 0.12);
}
</style>
