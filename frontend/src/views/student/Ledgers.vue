<template>
  <div class="page fd-page fd-student-ledgers">
    <PageHeader title="课时流水" subtitle="净消耗 = 消耗合计，与调账无关；退费按原价冲减">
      <el-radio-group v-model="filter" size="small">
        <el-radio-button label="ALL">全部</el-radio-button>
        <el-radio-button label="IN">充值</el-radio-button>
        <el-radio-button label="OUT">消耗</el-radio-button>
      </el-radio-group>
    </PageHeader>

    <el-card>
      <template v-if="shown.length">
        <el-table :data="shown">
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
      </template>

      <EmptyState v-else :icon="Tickets" title="还没有课时流水" desc="充值、点名消耗、改判冲正都会在这里留下记录。" />
    </el-card>
  </div>
</template>

<script lang="ts" src="./Ledgers.ts"></script>

<style scoped src="./Ledgers.css"></style>
