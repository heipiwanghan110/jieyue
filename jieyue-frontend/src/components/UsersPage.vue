<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { fetchSalesGroupInfos } from "../api/salesGroupInfos";
import { createUser, fetchUsers, revealUserPassword, updateUser, updateUserStatus } from "../api/users";
import { DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from "../constants/pagination";
import { showConfirm } from "../lib/confirm";
const users = ref([]);
const salesGroupInfos = ref([]);
const loading = ref(false);
const pageError = ref("");
const formError = ref("");
const formVisible = ref(false);
const editingId = ref(null);
const submitting = ref(false);
const revealedPasswords = ref({});
const revealModalVisible = ref(false);
const revealTargetUser = ref(null);
const revealAdminPassword = ref("");
const revealError = ref("");
const revealSubmitting = ref(false);
const statusUpdatingId = ref(null);

const roleOptions = [
  { value: "ADMIN", label: "管理员" },
  { value: "SALES", label: "销售员" },
  { value: "SALES_LEAD", label: "销售组长" },
  { value: "WAREHOUSE", label: "仓库" },
];

const filters = reactive({
  username: "",
  displayName: "",
  salesGroup: "",
});

const pageSizeOptions = PAGE_SIZE_OPTIONS;

const pagination = reactive({
  page: 0,
  size: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
});

const emptyForm = () => ({
  username: "",
  password: "",
  displayName: "",
  role: "SALES",
  salesGroup: "",
});

const form = reactive(emptyForm());

const showListSection = computed(() => !formVisible.value);

const salesGroupShortNameOptions = computed(() =>
  salesGroupInfos.value
    .map((item) => item.companyShortName)
    .filter(Boolean),
);

const salesGroupFormOptions = computed(() => {
  if (form.salesGroup && !salesGroupShortNameOptions.value.includes(form.salesGroup)) {
    return [form.salesGroup, ...salesGroupShortNameOptions.value];
  }
  return salesGroupShortNameOptions.value;
});

const requiresSalesGroupProfile = computed(() => form.role !== "ADMIN");
function resetForm() {
  Object.assign(form, emptyForm());
  editingId.value = null;
  formError.value = "";
}

function openCreateForm() {
  resetForm();
  formVisible.value = true;
}

function openEditForm(user) {
  editingId.value = user.id;
  form.username = user.username;
  form.password = "";
  form.displayName = user.displayName;
  form.role = user.role;
  form.salesGroup = user.salesGroup || "";
  formError.value = "";
  formVisible.value = true;
}

function closeForm() {
  formVisible.value = false;
  resetForm();
}

async function loadSalesGroupOptions() {
  try {
    const result = await fetchSalesGroupInfos({ page: 0, size: 200 });
    salesGroupInfos.value = result.content ?? [];
  } catch {
    salesGroupInfos.value = [];
  }
}

async function loadUsers() {
  loading.value = true;
  pageError.value = "";

  try {
    const result = await fetchUsers({
      ...filters,
      page: pagination.page,
      size: pagination.size,
    });
    users.value = result.content;
    revealedPasswords.value = {};
    pagination.page = result.page;
    pagination.size = result.size;
    pagination.totalPages = result.totalPages;
    pagination.totalElements = result.totalElements;
  } catch (error) {
    pageError.value = error.message || "加载用户列表失败";
    users.value = [];
  } finally {
    loading.value = false;
  }
}

async function handleSearch() {
  pagination.page = 0;
  await loadUsers();
}

async function goToPage(page) {
  pagination.page = page;
  await loadUsers();
}

async function changePageSize(size) {
  pagination.size = size;
  pagination.page = 0;
  await loadUsers();
}

async function handleSubmit() {
  if (!editingId.value && !form.username.trim()) {
    formError.value = "登录账号为必填项";
    return;
  }
  if (!editingId.value && !form.password.trim()) {
    formError.value = "密码为必填项";
    return;
  }
  if (requiresSalesGroupProfile.value && !form.salesGroup.trim()) {
    formError.value = "所属销售组为必填项";
    return;
  }
  if (requiresSalesGroupProfile.value && !form.displayName.trim()) {
    formError.value = "显示名称为必填项";
    return;
  }
  if (form.role === "ADMIN" && !form.displayName.trim()) {
    form.displayName = form.username.trim();
  }

  submitting.value = true;
  formError.value = "";

  const payload = {
    username: form.username.trim(),
    password: form.password.trim() || null,
    displayName: form.displayName.trim(),
    role: form.role,
    salesGroup: form.salesGroup.trim() || null,
  };

  try {
    if (editingId.value) {
      await updateUser(editingId.value, payload);
    } else {
      await createUser(payload);
    }
    closeForm();
    await loadUsers();
  } catch (error) {
    formError.value = error.message || "保存用户失败";
  } finally {
    submitting.value = false;
  }
}

function displayPassword(user) {
  if (revealedPasswords.value[user.id]) {
    return revealedPasswords.value[user.id];
  }
  return user.passwordRevealable ? "***" : "—";
}

function isPasswordRevealed(user) {
  return Boolean(revealedPasswords.value[user.id]);
}

function openRevealModal(user) {
  if (!user.passwordRevealable) {
    return;
  }
  if (isPasswordRevealed(user)) {
    const next = { ...revealedPasswords.value };
    delete next[user.id];
    revealedPasswords.value = next;
    return;
  }
  revealTargetUser.value = user;
  revealAdminPassword.value = "";
  revealError.value = "";
  revealModalVisible.value = true;
}

function closeRevealModal() {
  revealModalVisible.value = false;
  revealTargetUser.value = null;
  revealAdminPassword.value = "";
  revealError.value = "";
}

async function handleToggleStatus(user) {
  const nextEnabled = !user.enabled;
  const actionLabel = nextEnabled ? "启用" : "禁用";
  if (!(await showConfirm(`确定${actionLabel}用户「${user.username}」吗？`))) {
    return;
  }

  statusUpdatingId.value = user.id;
  pageError.value = "";

  try {
    await updateUserStatus(user.id, nextEnabled);
    await loadUsers();
  } catch (error) {
    pageError.value = error.message || `${actionLabel}用户失败`;
  } finally {
    statusUpdatingId.value = null;
  }
}

async function confirmRevealPassword() {
  if (!revealTargetUser.value) {
    return;
  }
  if (!revealAdminPassword.value.trim()) {
    revealError.value = "请输入管理员密码";
    return;
  }

  revealSubmitting.value = true;
  revealError.value = "";

  try {
    const result = await revealUserPassword(revealTargetUser.value.id, revealAdminPassword.value.trim());
    revealedPasswords.value = {
      ...revealedPasswords.value,
      [revealTargetUser.value.id]: result.password,
    };
    closeRevealModal();
  } catch (error) {
    revealError.value = error.message || "查看密码失败";
  } finally {
    revealSubmitting.value = false;
  }
}

onMounted(async () => {
  await Promise.all([loadUsers(), loadSalesGroupOptions()]);
});
</script>

<template>
  <section class="panel" data-test="users-page">
    <div class="panel-head">
      <div>
        <h2>用户管理</h2>
        <p>维护登录账号、密码、角色与所属销售组。</p>
      </div>
      <button
        v-if="!formVisible"
        class="primary-action"
        data-test="user-create-button"
        type="button"
        @click="openCreateForm"
      >
        新增用户
      </button>
    </div>

    <form v-if="showListSection" class="filters compact" @submit.prevent="handleSearch">
      <label>
        登录账号
        <input
          v-model="filters.username"
          data-test="user-search-username"
          placeholder="登录账号"
        />
      </label>
      <label>
        显示名称
        <input
          v-model="filters.displayName"
          data-test="user-search-display-name"
          placeholder="显示名称"
        />
      </label>
      <label>
        销售组
        <select v-model="filters.salesGroup" data-test="user-search-sales-group">
          <option value="">全部</option>
          <option
            v-for="shortName in salesGroupShortNameOptions"
            :key="`search-${shortName}`"
            :value="shortName"
          >
            {{ shortName }}
          </option>
        </select>
      </label>
      <button class="primary-action" data-test="user-search-submit" type="submit">查询</button>
    </form>

    <p v-if="showListSection && pageError" class="page-error" role="alert">{{ pageError }}</p>
    <p v-else-if="showListSection && loading" class="page-hint">正在加载用户列表…</p>

    <div v-if="formVisible" class="customer-form-card">
      <div class="panel-head compact-head">
        <h3>{{ editingId ? "编辑用户" : "新增用户" }}</h3>
        <button class="ghost-action" type="button" @click="closeForm">取消</button>
      </div>

      <form class="customer-form" data-test="user-form" @submit.prevent="handleSubmit">
        <label>
          登录账号
          <input
            v-model="form.username"
            data-test="user-form-username"
            placeholder="例如 sales01"
            :readonly="Boolean(editingId)"
          />
        </label>
        <label>
          密码
          <input
            v-model="form.password"
            data-test="user-form-password"
            type="password"
            :placeholder="editingId ? '留空则不修改' : '设置登录密码'"
          />
        </label>
        <label>
          所属销售组
          <select
            v-model="form.salesGroup"
            data-test="user-form-sales-group"
            :required="requiresSalesGroupProfile"
          >
            <option value="">请选择公司简称</option>
            <option
              v-for="shortName in salesGroupFormOptions"
              :key="shortName"
              :value="shortName"
            >
              {{ shortName }}
            </option>
          </select>
        </label>
        <label>
          显示名称
          <input
            v-model="form.displayName"
            data-test="user-form-display-name"
            :placeholder="requiresSalesGroupProfile ? '请输入显示名称' : '可选，留空则使用登录账号'"
            :required="requiresSalesGroupProfile"
          />
        </label>
        <label>
          角色
          <select v-model="form.role" data-test="user-form-role">
            <option v-for="option in roleOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>

        <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

        <div class="form-actions span-2">
          <button class="primary-action" data-test="user-form-submit" type="submit" :disabled="submitting">
            {{ submitting ? "保存中…" : "保存" }}
          </button>
        </div>
      </form>
    </div>

    <div v-if="showListSection" class="table-wrap">
      <table data-test="user-table">
        <thead>
          <tr>
            <th>登录账号</th>
            <th>密码</th>
            <th>所属销售组</th>
            <th>显示名称</th>
            <th>角色</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!loading && users.length === 0">
            <td colspan="7" class="empty-row">暂无用户</td>
          </tr>
          <tr v-for="user in users" :key="user.id">
            <td>{{ user.username }}</td>
            <td>
              <div class="password-cell">
                <span class="password-mask" :data-test="`user-password-${user.id}`">{{ displayPassword(user) }}</span>
                <button
                  v-if="user.passwordRevealable"
                  class="password-toggle"
                  :data-test="`user-password-toggle-${user.id}`"
                  type="button"
                  :title="isPasswordRevealed(user) ? '隐藏密码' : '查看密码'"
                  :aria-label="isPasswordRevealed(user) ? '隐藏密码' : '查看密码'"
                  @click="openRevealModal(user)"
                >
                  <svg v-if="isPasswordRevealed(user)" viewBox="0 0 24 24" aria-hidden="true">
                    <path
                      d="M3.3 3.3 20.7 20.7M10.7 10.9a2.5 2.5 0 0 0 3.5 3.5M6.1 6.1C4.2 7.5 2.8 9.4 2 12c1.5 4.5 6 7.5 10 7.5 1.8 0 3.5-.5 5-1.3M9.9 5.1A10.8 10.8 0 0 1 12 4.5c4 0 8.5 3 10 7.5-.6 1.8-1.7 3.4-3.1 4.6"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="1.8"
                      stroke-linecap="round"
                    />
                  </svg>
                  <svg v-else viewBox="0 0 24 24" aria-hidden="true">
                    <path
                      d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z"
                      fill="none"
                      stroke="currentColor"
                      stroke-width="1.8"
                    />
                    <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
                  </svg>
                </button>
              </div>
            </td>
            <td>{{ user.salesGroup || "—" }}</td>
            <td>{{ user.displayName }}</td>
            <td>{{ user.roleLabel }}</td>
            <td>
              <span
                class="tag"
                :class="user.enabled ? 'green' : 'gray'"
                :data-test="`user-status-${user.id}`"
              >
                {{ user.enabledLabel || (user.enabled ? "启用" : "禁用") }}
              </span>
            </td>
            <td>
              <div class="table-actions">
                <button
                  class="ghost-action table-action"
                  :data-test="`user-edit-${user.id}`"
                  type="button"
                  @click="openEditForm(user)"
                >
                  编辑
                </button>
                <button
                  class="ghost-action table-action"
                  :data-test="`user-toggle-status-${user.id}`"
                  type="button"
                  :disabled="statusUpdatingId === user.id"
                  @click="handleToggleStatus(user)"
                >
                  {{ statusUpdatingId === user.id ? "处理中…" : user.enabled ? "禁用" : "启用" }}
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="showListSection && !loading && pagination.totalElements > 0" class="pagination" data-test="users-pagination">
      <button
        class="ghost-action"
        data-test="users-prev-page"
        type="button"
        :disabled="pagination.page <= 0"
        @click="goToPage(pagination.page - 1)"
      >
        上一页
      </button>
      <span data-test="users-page-info">
        第 {{ pagination.page + 1 }} / {{ pagination.totalPages }} 页（共 {{ pagination.totalElements }} 条）
      </span>
      <label class="pagination-size">
        每页
        <select
          data-test="users-page-size"
          :value="pagination.size"
          @change="changePageSize(Number($event.target.value))"
        >
          <option v-for="option in pageSizeOptions" :key="option" :value="option">{{ option }} 条</option>
        </select>
      </label>
      <button
        class="ghost-action"
        data-test="users-next-page"
        type="button"
        :disabled="pagination.page >= pagination.totalPages - 1"
        @click="goToPage(pagination.page + 1)"
      >
        下一页
      </button>
    </div>

    <div
      v-if="revealModalVisible"
      class="modal-backdrop"
      data-test="user-reveal-password-modal"
      @click.self="closeRevealModal"
    >
      <div class="modal-card">
        <div class="panel-head compact-head">
          <h3>验证管理员密码</h3>
          <button class="ghost-action" data-test="user-reveal-close" type="button" @click="closeRevealModal">
            关闭
          </button>
        </div>
        <p class="panel-hint">
          查看用户「{{ revealTargetUser?.username }}」的密码前，请先输入当前管理员密码。
        </p>
        <form class="customer-form" data-test="user-reveal-form" @submit.prevent="confirmRevealPassword">
          <label class="span-2">
            管理员密码
            <input
              v-model="revealAdminPassword"
              data-test="user-reveal-admin-password"
              type="password"
              placeholder="请输入管理员密码"
            />
          </label>
          <p v-if="revealError" class="form-error span-2" role="alert">{{ revealError }}</p>
          <div class="form-actions span-2">
            <button
              class="primary-action"
              data-test="user-reveal-submit"
              type="submit"
              :disabled="revealSubmitting"
            >
              {{ revealSubmitting ? "验证中…" : "确认查看" }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </section>
</template>
