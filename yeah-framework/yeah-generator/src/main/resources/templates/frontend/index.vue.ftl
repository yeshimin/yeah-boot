<template>
  <div class="${table.domainName}-manage-container">
    <div class="search-bar">
      <el-form
        :inline="true"
        :model="queryForm"
        class="search-form"
        @keydown.enter.capture.prevent.stop="handleQuery"
        @submit.prevent="handleQuery"
      >
<#list table.queryColumns as column>
        <el-form-item label="${column.label?html}">
<#if column.component == "select">
          <el-select v-model="queryForm.${column.propertyName}" clearable placeholder="请选择${column.label?html}">
<#list column.enumOptions as option>
<#if column.enumValueNumeric>
            <el-option label="${option.label?html}" :value="${option.value}" />
<#else>
            <el-option label="${option.label?html}" value="${option.value?js_string}" />
</#if>
</#list>
          </el-select>
<#elseif column.component == "switch">
          <el-select v-model="queryForm.${column.propertyName}" clearable placeholder="请选择${column.label?html}">
            <el-option label="是" :value="true" />
            <el-option label="否" :value="false" />
          </el-select>
<#elseif column.component == "input-number">
          <el-input-number v-model="queryForm.${column.propertyName}" :controls="false" placeholder="请输入${column.label?html}" />
<#elseif column.component == "date-picker">
          <el-date-picker v-model="queryForm.${column.propertyName}" type="date" value-format="YYYY-MM-DD" placeholder="请选择${column.label?html}" />
<#elseif column.component == "datetime-picker">
          <el-date-picker v-model="queryForm.${column.propertyName}" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="请选择${column.label?html}" />
<#elseif column.component == "time-picker">
          <el-time-picker v-model="queryForm.${column.propertyName}" value-format="HH:mm:ss" placeholder="请选择${column.label?html}" />
<#else>
          <el-input v-model="queryForm.${column.propertyName}" clearable placeholder="请输入${column.label?html}" />
</#if>
        </el-form-item>
</#list>
        <el-form-item>
          <el-button type="primary" native-type="submit">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="action-bar">
      <div class="action-buttons">
        <el-button v-if="canCreate" type="primary" @click="handleCreate">
          <el-icon><Plus /></el-icon>新增
        </el-button>
        <el-button v-if="canDelete" type="danger" :disabled="!hasSelectedRows" @click="handleBatchDelete">
          批量删除
        </el-button>
      </div>
    </div>

    <div class="table-container">
      <el-table
        ref="tableRef"
        v-loading="tableLoading"
        :data="tableData"
        stripe
        height="100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column v-if="canDelete" type="selection" width="55" />
<#list table.listColumns as column>
<#if column.enumOptions?has_content>
        <el-table-column label="${column.label?html}" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            {{ ${column.propertyName}Labels[String(row.${column.propertyName})] ?? row.${column.propertyName} ?? '' }}
          </template>
        </el-table-column>
<#elseif column.tsType == "boolean">
        <el-table-column label="${column.label?html}" min-width="100" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.${column.propertyName} ? '是' : '否' }}
          </template>
        </el-table-column>
<#else>
        <el-table-column prop="${column.propertyName}" label="${column.label?html}" min-width="140" show-overflow-tooltip />
</#if>
</#list>
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column v-if="hasRowActions" label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="table-row-actions">
              <el-button v-if="canUpdate" link type="primary" @click="handleEdit(row)">编辑</el-button>
              <el-button v-if="canDelete" link type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="pagination-container">
      <el-pagination
        v-model:current-page="pagination.currentPage"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="620px"
      :close-on-click-modal="!submitting"
      :close-on-press-escape="!submitting"
      :show-close="!submitting"
      @closed="handleDialogClose"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
<#list table.formColumns as column>
        <el-form-item label="${column.label?html}" prop="${column.propertyName}">
<#if column.component == "textarea">
          <el-input
            v-model="form.${column.propertyName}"
            type="textarea"
            :rows="3"
<#if column.length?? && column.length gt 0>
            maxlength="${column.length}"
            show-word-limit
</#if>
            placeholder="请输入${column.label?html}"
          />
<#elseif column.component == "select">
          <el-select v-model="form.${column.propertyName}" clearable placeholder="请选择${column.label?html}" style="width: 100%">
<#list column.enumOptions as option>
<#if column.enumValueNumeric>
            <el-option label="${option.label?html}" :value="${option.value}" />
<#else>
            <el-option label="${option.label?html}" value="${option.value?js_string}" />
</#if>
</#list>
          </el-select>
<#elseif column.component == "switch">
          <el-switch v-model="form.${column.propertyName}" />
<#elseif column.component == "input-number">
          <el-input-number v-model="form.${column.propertyName}" :controls="false" style="width: 100%" />
<#elseif column.component == "date-picker">
          <el-date-picker v-model="form.${column.propertyName}" type="date" value-format="YYYY-MM-DD" placeholder="请选择${column.label?html}" style="width: 100%" />
<#elseif column.component == "datetime-picker">
          <el-date-picker v-model="form.${column.propertyName}" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="请选择${column.label?html}" style="width: 100%" />
<#elseif column.component == "time-picker">
          <el-time-picker v-model="form.${column.propertyName}" value-format="HH:mm:ss" placeholder="请选择${column.label?html}" style="width: 100%" />
<#else>
<#if column.length?? && column.length gt 0>
          <el-input
            v-model="form.${column.propertyName}"
<#if column.sensitive>
            type="password"
</#if>
            maxlength="${column.length}"
            placeholder="请输入${column.label?html}"
          />
<#else>
          <el-input
            v-model="form.${column.propertyName}"
<#if column.sensitive>
            type="password"
</#if>
            placeholder="请输入${column.label?html}"
          />
</#if>
</#if>
        </el-form-item>
</#list>
      </el-form>
      <template #footer>
        <el-button :disabled="submitting" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type TableInstance } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import {
  create${table.entityName},
  delete${table.entityName},
  get${table.entityName}Detail,
  query${table.entityName}Page,
  update${table.entityName},
} from '@/api/${table.domainName}'
import type {
  ${table.entityName}CreateRequest,
  ${table.entityClassName},
  ${table.entityName}QueryParams,
  ${table.entityName}UpdateRequest,
} from '@/types/${table.domainName}'

interface ${table.entityName}Form {
  id?: number
<#list table.formColumns as column>
<#if column.tsType == "boolean">
  ${column.propertyName}: boolean
<#else>
  ${column.propertyName}?: ${column.tsType}
</#if>
</#list>
}

const authStore = useAuthStore()
const tableLoading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('')
const tableData = ref<${table.entityClassName}[]>([])
const selectedRows = ref<${table.entityClassName}[]>([])
const tableRef = ref<TableInstance>()
const formRef = ref<FormInstance>()
const editingId = ref<number | null>(null)

const pagination = reactive({ currentPage: 1, pageSize: 10, total: 0 })
const queryForm = reactive<${table.entityName}QueryParams>({})
const form = reactive<${table.entityName}Form>(createEmptyForm())
<#list table.listColumns as column>
<#if column.enumOptions?has_content>

const ${column.propertyName}Labels: Record<string, string> = {
<#list column.enumOptions as option>
  '${option.value?js_string}': '${option.label?js_string}',
</#list>
}
</#if>
</#list>

const canCreate = computed(() => authStore.hasPermission('view:${table.permissionPrefix}:create'))
const canUpdate = computed(() => authStore.hasPermission('view:${table.permissionPrefix}:update'))
const canDelete = computed(() => authStore.hasPermission('view:${table.permissionPrefix}:delete'))
const hasRowActions = computed(() => canUpdate.value || canDelete.value)
const selectedIds = computed(() => selectedRows.value.map((row) => row.id))
const hasSelectedRows = computed(() => selectedIds.value.length > 0)

const formRules: FormRules = {
<#list table.formColumns as column>
<#if column.required>
  ${column.propertyName}: [{ required: true, message: '请填写${column.label?js_string}', trigger: ['blur', 'change'] }],
</#if>
</#list>
}

function createEmptyForm(): ${table.entityName}Form {
  return {
<#list table.formColumns as column>
<#if column.tsType == "boolean">
    ${column.propertyName}: false,
<#else>
    ${column.propertyName}: undefined,
</#if>
</#list>
  }
}

function clearSelection() {
  selectedRows.value = []
  tableRef.value?.clearSelection()
}

function handleSelectionChange(rows: ${table.entityClassName}[]) {
  selectedRows.value = rows
}

async function loadData() {
  clearSelection()
  tableLoading.value = true
  try {
    const response = await query${table.entityName}Page({
      current: pagination.currentPage,
      size: pagination.pageSize,
      ...queryForm,
    })
    tableData.value = response.data.records
    pagination.total = response.data.total
  } finally {
    tableLoading.value = false
  }
}

function handleQuery() {
  pagination.currentPage = 1
  void loadData()
}

function handleReset() {
  Object.keys(queryForm).forEach((key) => {
    delete (queryForm as Record<string, unknown>)[key]
  })
  pagination.currentPage = 1
  void loadData()
}

function handleSizeChange() {
  pagination.currentPage = 1
  void loadData()
}

function handleCurrentChange() {
  void loadData()
}

function handleCreate() {
  Object.assign(form, createEmptyForm())
  editingId.value = null
  formRef.value?.clearValidate()
  dialogTitle.value = '新增${table.pageTitle?js_string}'
  dialogVisible.value = true
}

async function handleEdit(row: ${table.entityClassName}) {
  const response = await get${table.entityName}Detail(row.id)
  Object.assign(form, createEmptyForm(), response.data)
  editingId.value = row.id
  formRef.value?.clearValidate()
  dialogTitle.value = '编辑${table.pageTitle?js_string}'
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  const currentId = editingId.value
  submitting.value = true
  try {
    if (currentId) {
      await update${table.entityName}({ ...form, id: currentId } as ${table.entityName}UpdateRequest)
    } else {
      await create${table.entityName}({ ...form } as ${table.entityName}CreateRequest)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: ${table.entityClassName}) {
  try {
    await ElMessageBox.confirm('确认删除该${table.pageTitle?js_string}吗？', '提示', { type: 'warning' })
  } catch {
    return
  }
  await delete${table.entityName}([row.id])
  ElMessage.success('删除成功')
  await loadData()
}

async function handleBatchDelete() {
  const ids = selectedIds.value
  if (ids.length === 0) {
    return
  }
  try {
    await ElMessageBox.confirm('确定要删除选中的 ' + ids.length + ' 条记录吗？', '警告', { type: 'warning' })
  } catch {
    return
  }
  await delete${table.entityName}(ids)
  ElMessage.success('批量删除成功')
  await loadData()
}

function handleDialogClose() {
  Object.assign(form, createEmptyForm())
  editingId.value = null
  formRef.value?.clearValidate()
}

onMounted(() => {
  void loadData()
})
</script>

<style scoped>
.${table.domainName}-manage-container {
  width: 100%;
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background-color: #fff;
  padding: 20px;
}

.search-bar {
  margin-bottom: 20px;
}

.search-form {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}

.table-container {
  flex: 1;
  min-height: 0;
  margin-top: 20px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
