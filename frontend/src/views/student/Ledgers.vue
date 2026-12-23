<template>
  <div class="page fd-page">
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
              <span class="num time">{{ formatTime(row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="110">
            <template #default="{ row }"><StatusTag kind="ledger" :code="row.type" /></template>
          </el-table-column>
          <el-table-column label="变动" width="110" align="right">
            <template #default="{ row }">
              <span class="num delta" :class="Number(row.changeHours) >= 0 ? 'plus' : 'minus'">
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

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Tickets } from '@element-plus/icons-vue'
import { ledgerApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'

const rows = ref<any[]>([])
const filter = ref<'ALL' | 'IN' | 'OUT'>('ALL')

const shown = computed(() => {
  const list = rows.value || []
  if (filter.value === 'ALL') return list
  return list.filter((r) =>
    filter.value === 'IN' ? Number(r.changeHours) > 0 : Number(r.changeHours) < 0
  )
})

/** 后端 createdAt 是 LocalDateTime，序列化为 2026-10-14T15:02:52 → 显示成 2026-10-14 15:02 */
function formatTime(v: string) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}

onMounted(async () => {
  rows.value = ((await ledgerApi.list({ offset: 0, limit: 200 })) as any).data
})
</script>

<style scoped>
.time {
  color: var(--text-2);
}
.delta.plus {
  color: var(--ok-500);
  font-weight: var(--fw-semibold);
}
.delta.minus {
  color: var(--danger-500);
  font-weight: var(--fw-semibold);
}
</style>
