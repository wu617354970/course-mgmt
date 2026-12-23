<template>
  <div class="page fd-page fd-teachers">
    <PageHeader title="老师管理" subtitle="登记老师所属公司，孩子跨机构报班时可以区分" />

    <el-card>
      <template #header>
        <div class="fd-toolbar fd-teachers__bar">
          <div class="fd-toolbar__filters">
            <!-- 查询同时匹配姓名、电话和所属公司 -->
            <el-input
              v-model="q"
              placeholder="姓名/电话/所属公司"
              class="fd-toolbar__search"
              clearable
            />
            <el-button @click="load">查询</el-button>
          </div>
          <el-button type="primary" @click="openCreate">新增老师</el-button>
        </div>
      </template>
      <el-table :data="rows" empty-text="暂无数据">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="姓名" />
        <el-table-column prop="company" label="所属公司" min-width="140" />
        <el-table-column prop="phone" label="电话" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">{{ entityStatusLabel(row.status) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="openAccount(row)">开账号</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-dialog v-model="visible" :title="form.id ? '编辑老师' : '新增老师'" width="440px">
        <el-form :model="form" label-width="90px">
          <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
          <el-form-item label="所属公司"><el-input v-model="form.company" placeholder="例如：车库创客" /></el-form-item>
          <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="visible = false">取消</el-button>
          <el-button type="primary" @click="save">保存</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="accVisible" title="开通登录账号" width="420px">
        <el-form :model="accForm" label-width="90px">
          <el-form-item label="登录名"><el-input v-model="accForm.username" /></el-form-item>
          <el-form-item label="初始密码"><el-input v-model="accForm.password" /></el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="accVisible = false">取消</el-button>
          <el-button type="primary" @click="saveAccount">开通</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script lang="ts" src="./teachers.ts"></script>

<style scoped src="./teachers.css"></style>
