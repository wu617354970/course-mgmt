<template>
  <div class="page fd-page fd-teacher-lessons">
    <PageHeader title="我的课表" subtitle="只显示我授课的课次" />

    <el-card>
      <template #header>
        <div class="fd-toolbar fd-teacher-lessons__bar">
          <div class="fd-toolbar__filters fd-teacher-lessons__filters">
            <!-- 日期区间之外，老师还可按类型和班级缩小课次范围 -->
            <el-date-picker
              v-model="range"
              class="fd-toolbar__date"
              type="daterange"
              value-format="YYYY-MM-DD"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
            />
            <el-select v-model="filter.courseTypeId" placeholder="类型" clearable class="fd-toolbar__select">
              <el-option v-for="t in courseTypes" :key="t.id" :label="t.name" :value="t.id" />
            </el-select>
            <el-select v-model="filter.clazzId" placeholder="班级" clearable class="fd-toolbar__select fd-toolbar__select--wide">
              <el-option v-for="c in clazzes" :key="c.clazzId" :label="c.clazzName" :value="c.clazzId" />
            </el-select>
            <el-button @click="load">查询</el-button>
          </div>
        </div>
      </template>
      <el-table :data="rows" empty-text="暂无数据">
        <el-table-column prop="lessonDate" label="日期" width="120" />
        <el-table-column label="时间" width="150">
          <template #default="{ row }">{{ hm(row.startTime) }}–{{ hm(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="courseTypeName" label="类型" width="110" />
        <el-table-column prop="clazzName" label="班级" />
        <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
        <el-table-column prop="deductHours" label="扣课时" width="90" />
        <el-table-column label="进度" width="100">
          <template #default="{ row }">{{ row.markedCount }}/{{ row.rosterCount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="lessonStatusTagType(row.status)">{{ lessonStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :disabled="row.status === 'CANCELLED'"
              @click="$router.push(`/teacher/lessons/${row.id}/attend`)"
            >
              点名
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script lang="ts" src="./Lessons.ts"></script>

<style scoped src="./Lessons.css"></style>
