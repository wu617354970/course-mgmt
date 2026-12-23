<template>
  <div class="page fd-page fd-admin-attendance">
    <PageHeader title="代点名" subtitle="管理员可对任意课次代点名" />

    <el-card>
      <template #header>
        <div class="fd-toolbar fd-admin-attendance__filters">
          <div class="fd-toolbar__filters">
            <!-- 时间区间按上课日期过滤，含起止当天 -->
            <el-date-picker
              v-model="range"
              class="fd-toolbar__date"
              type="daterange"
              value-format="YYYY-MM-DD"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
            />
            <el-select v-model="filter.clazzId" placeholder="班级" clearable class="fd-toolbar__select fd-toolbar__select--wide">
              <el-option v-for="c in clazzes" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-select v-model="filter.teacherId" placeholder="老师" clearable class="fd-toolbar__select fd-toolbar__select--teacher">
              <el-option v-for="t in teachers" :key="t.id" :label="teacherLabel(t.name, t.company)" :value="t.id" />
            </el-select>
            <el-select v-model="filter.company" placeholder="所属公司" clearable class="fd-toolbar__select fd-toolbar__select--company">
              <el-option v-for="c in companies" :key="c" :label="c" :value="c" />
            </el-select>
            <el-select v-model="filter.status" placeholder="状态" clearable class="fd-toolbar__select">
              <el-option v-for="opt in LESSON_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <el-button @click="onSearch">查询课次</el-button>
          </div>
        </div>
      </template>

      <el-table :data="rows" empty-text="没有符合条件的课次">
        <el-table-column prop="lessonDate" label="日期" width="120" />
        <el-table-column label="时间" width="140">
          <template #default="{ row }">{{ hm(row.startTime) }}–{{ hm(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="clazzName" label="班级" />
        <el-table-column label="老师" min-width="160">
          <template #default="{ row }">{{ teacherLabel(row.teacherName, row.teacherCompany) }}</template>
        </el-table-column>
        <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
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
            <el-button link type="primary" :disabled="row.status === 'CANCELLED'" @click="openMark(row)">点名</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="fd-admin-attendance__pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="page.total"
          :page-size="page.limit"
          :page-sizes="[15, 20, 50, 100]"
          :current-page="Math.floor(page.offset / page.limit) + 1"
          @current-change="onPageChange"
          @size-change="onSizeChange"
        />
      </div>

      <el-dialog v-model="markVisible" :title="`点名 - ${current?.clazzName || ''} ${current?.teacherCompany || ''} ${current?.lessonDate || ''}`" width="720px">
        <el-alert v-if="warnings.length" type="warning" :closable="false" class="fd-admin-attendance__warn">
          <div v-for="w in warnings" :key="w.studentId">学员 {{ w.studentId }}：{{ w.message }}</div>
        </el-alert>
        <el-table :data="roster" empty-text="暂无数据">
          <el-table-column prop="studentId" label="ID" width="70" />
          <el-table-column prop="name" label="姓名" width="120" />
          <el-table-column label="剩余课时" width="120">
            <template #default="{ row }">
              <el-tag :type="row.lowHours ? 'danger' : 'success'">{{ row.remainHours }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="请假" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.leaveStatus" type="warning">已批准</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="考勤">
            <template #default="{ row }">
              <!-- 已请假学员只展示状态；管理员改到课走单独确认，避免误扣 -->
              <div v-if="row._status === 'LEAVE'" class="fd-admin-attendance__leave">
                <el-tag type="warning">请假</el-tag>
                <el-button link type="primary" @click="row._status = 'PRESENT'">改为到课</el-button>
              </div>
              <el-radio-group v-else v-model="row._status">
                <el-radio label="PRESENT">到课</el-radio>
                <el-radio label="ABSENT">缺勤</el-radio>
              </el-radio-group>
            </template>
          </el-table-column>
        </el-table>
        <template #footer>
          <el-button @click="markVisible = false">取消</el-button>
          <el-button type="primary" @click="submit">提交点名</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script lang="ts" src="/src/views/admin/Attendance.ts"></script>

<style scoped src="/src/views/admin/Attendance.css"></style>
