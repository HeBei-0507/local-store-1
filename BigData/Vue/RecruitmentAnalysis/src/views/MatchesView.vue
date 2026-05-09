<script setup>
import { computed, onMounted, ref } from 'vue'
import { getMatches } from '@/api/analysis'
import ChartPanel from '@/components/ChartPanel.vue'

const loading = ref(true)
const data = ref({})

const loadData = async () => {
  loading.value = true
  const res = await getMatches()
  data.value = res.data
  loading.value = false
}

const statusOption = computed(() => ({
  tooltip: { trigger: 'item' },
  series: [{ type: 'pie', radius: '65%', data: data.value.statusDistribution || [] }],
}))

const scoreOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (data.value.scoreDistribution || []).map((item) => item.name), axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.scoreDistribution || []).map((item) => item.value), itemStyle: { color: '#fa8c16' } }],
}))

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (data.value.applicationTrend || []).map((item) => item.name), axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'line', smooth: true, data: (data.value.applicationTrend || []).map((item) => item.value), itemStyle: { color: '#52c41a' } }],
}))

const rateOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'value', axisLabel: { color: '#d8e5ff', formatter: '{value}%' } },
  yAxis: { type: 'category', data: (data.value.matchRateByCategory || []).map((item) => item.name).reverse(), axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.matchRateByCategory || []).map((item) => item.value).reverse(), itemStyle: { color: '#722ed1' } }],
}))

onMounted(loadData)
</script>

<template>
  <el-skeleton v-if="loading" :rows="8" animated class="loading-box" />
  <div v-else class="panel-grid two-cols">
    <div class="panel-card">
      <div class="panel-title">投递状态分布</div>
      <ChartPanel :option="statusOption" />
    </div>
    <div class="panel-card">
      <div class="panel-title">匹配分数分布</div>
      <ChartPanel :option="scoreOption" />
    </div>
    <div class="panel-card">
      <div class="panel-title">投递趋势</div>
      <ChartPanel :option="trendOption" />
    </div>
    <div class="panel-card">
      <div class="panel-title">岗位类别匹配率</div>
      <ChartPanel :option="rateOption" />
    </div>
  </div>
</template>
