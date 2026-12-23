<template>
  <div class="page fd-page fd-student-ledgers">
    <PageHeader title="课时流水" subtitle="净消耗 = 消耗合计，与调账无关；退费按原价冲减" />

    <el-card>
      <template #header>
        <div class="fd-toolbar fd-student-ledgers__filters">
          <div class="fd-toolbar__filters">
            <!-- 时间区间按流水写入日期过滤，含起止当天 -->
            <el-date-picker
              v-model="range"
              class="fd-toolbar__date"
              type="daterange"
              value-format="YYYY-MM-DD"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
            />
            <el-select v-model="filter.courseTypeId" placeholder="课程类型" clearable class="fd-toolbar__select">
              <el-option v-for="t in courseTypes" :key="t.id" :label="t.name" :value="t.id" />
            </el-select>
            <el-select v-model="filter.type" placeholder="流水类型" clearable class="fd-toolbar__select">
              <el-option v-for="opt in typeOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <el-button @click="onSearch">查询</el-button>
          </div>
        </div>
      </template>

      <el-table :data="rows" empty-text="没有符合条件的流水">
        <el-table-column label="时间" width="170">
          <template #default="{ row }">
            <span class="num fd-student-ledgers__time">{{ formatTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }"><StatusTag kind="ledger" :code="row.type" /></template>
        </el-table-column>
        <!-- 课程类型用来区分各课时包 -->
        <el-table-column label="课程类型" min-width="120">
          <template #default="{ row }">{{ row.courseTypeName || '-' }}</template>
        </el-table-column>
        <!-- 上课日期取关联课次日期；充值、调账没有课次时显示横杠 -->
        <el-table-column label="上课日期" width="120">
          <template #default="{ row }">{{ row.lessonDate || '-' }}</template>
        </el-table-column>
        <el-table-column label="变动" width="110" align="right">
          <template #default="{ row }">
            <span
              class="num fd-student-ledgers__delta"
              :class="Number(row.changeHours) >= 0 ? 'fd-student-ledgers__delta--plus' : 'fd-student-ledgers__delta--minus'"
            >
              {{ Number(row.changeHours) > 0 ? '+' : '' }}{{ row.changeHours }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="变动后余额" width="120" align="right">
          <template #default="{ row }"><span class="num">{{ row.balanceAfter }}</span></template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" />
      </el-table>

      <div class="fd-student-ledgers__pager">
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
    </el-card>
  </div>
</template>

<script lang="ts" src="./Ledgers.ts"></script>

<style scoped src="./Ledgers.css"></style>
