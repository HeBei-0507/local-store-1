<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getDashboard } from '@/api/analysis'
import ChartPanel from '@/components/ChartPanel.vue'

const loading = ref(true)
const errorMessage = ref('')
const summary = ref({})
const cityJobTop = ref([])
const categoryDistribution = ref([])
const applicationTrend = ref([])
const skillTop = ref([])

const loadData = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getDashboard()
    const data = res?.data ?? res ?? {}
    summary.value = data.summary || {}
    cityJobTop.value = data.cityJobTop || []
    categoryDistribution.value = data.categoryDistribution || []
    applicationTrend.value = data.applicationTrend || []
    skillTop.value = data.skillTop || []
  } catch (error) {
    errorMessage.value = error?.response?.data?.message || error.message || '数据加载失败'
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

const barOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: cityJobTop.value.map((item) => item.name),
    axisLabel: { color: '#d8e5ff' },
  },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: cityJobTop.value.map((item) => item.value), itemStyle: { color: '#4ba3ff' } }],
}))

const pieOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, textStyle: { color: '#d8e5ff' } },
  series: [{ type: 'pie', radius: ['35%', '68%'], data: categoryDistribution.value }],
}))

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: applicationTrend.value.map((item) => item.name),
    axisLabel: { color: '#d8e5ff' },
  },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'line', smooth: true, data: applicationTrend.value.map((item) => item.value), itemStyle: { color: '#3ddc97' } }],
}))

const skillOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  yAxis: {
    type: 'category',
    data: skillTop.value.map((item) => item.name).reverse(),
    axisLabel: { color: '#d8e5ff' },
  },
  series: [{ type: 'bar', data: skillTop.value.map((item) => item.value).reverse(), itemStyle: { color: '#f7b955' } }],
}))

onMounted(loadData)
</script>

<template>
  <el-skeleton v-if="loading" :rows="8" animated class="loading-box" />
  <div v-else-if="errorMessage" class="panel-card">
    <div class="panel-title">数据加载失败</div>
    <div class="output-box">{{ errorMessage }}</div>
  </div>
  <template v-else>
    <div class="stats-grid">
      <div class="stat-card"><span>岗位总数</span><strong>{{ summary.jobCount }}</strong></div>
      <div class="stat-card"><span>求职者总数</span><strong>{{ summary.candidateCount }}</strong></div>
      <div class="stat-card"><span>投递总数</span><strong>{{ summary.applicationCount }}</strong></div>
      <div class="stat-card"><span>匹配成功数</span><strong>{{ summary.matchedCount }}</strong></div>
      <div class="stat-card"><span>岗位平均薪资</span><strong>{{ summary.averageSalary }}</strong></div>
      <div class="stat-card"><span>平均匹配分数</span><strong>{{ summary.averageMatchScore }}</strong></div>
      <div class="stat-card"><span>覆盖城市数</span><strong>{{ summary.cityCount }}</strong></div>
      <div class="stat-card"><span>企业数量</span><strong>{{ summary.companyCount }}</strong></div>
    </div>

    <div class="panel-grid two-cols">
      <div class="panel-card"><div class="panel-title">热门城市岗位数量 Top10</div><ChartPanel :option="barOption" /></div>
      <div class="panel-card"><div class="panel-title">岗位类别分布</div><ChartPanel :option="pieOption" /></div>
      <div class="panel-card"><div class="panel-title">投递趋势</div><ChartPanel :option="trendOption" /></div>
      <div class="panel-card"><div class="panel-title">技能热度 Top10</div><ChartPanel :option="skillOption" /></div>
    </div>
  </template>
</template>
