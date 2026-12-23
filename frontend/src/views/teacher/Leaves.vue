<template>
  <div class="page fd-page fd-teacher-leaves">
    <PageHeader title="请假审批" subtitle="只显示排给你的课次请假，通过后标为请假且不扣课时" />

    <el-card>
      <template #header>
        <div class="fd-toolbar fd-teacher-leaves__bar">
          <div class="fd-toolbar__filters">
            <!-- 默认看待审批，老师也可按状态回看已处理单据 -->
            <el-select v-model="status" placeholder="状态" clearable class="fd-toolbar__select">
              <el-option
                v-for="opt in LEAVE_STATUS_OPTIONS"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
              />
            </el-select>
            <el-button @click="load">查询</el-button>
          </div>
        </div>
      </template>
      <el-table :data="rows" empty-text="暂无数据">
        <el-table-column prop="studentName" label="学员" width="120" />
        <el-table-column prop="clazzName" label="班级" width="120" />
        <el-table-column prop="teacherCompany" label="所属公司" width="120" />
        <el-table-column label="范围" width="240">
          <template #default="{ row }">
            {{ row.startDate }} ~ {{ row.endDate }}
            <el-tag v-if="row.lessonId" size="small" class="fd-teacher-leaves__lesson-tag">
              课次#{{ row.lessonId }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="事由" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="leaveStatusTagType(row.status)">
              {{ leaveStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="success" @click="act(row, 'approve')">通过</el-button>
              <el-button link type="danger" @click="act(row, 'reject')">驳回</el-button>
            </template>
            <span v-else class="fd-teacher-leaves__done">已处理</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script lang="ts" src="./Leaves.ts"></script>

<style scoped src="./Leaves.css"></style>
