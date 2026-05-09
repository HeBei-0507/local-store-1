<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getJobs } from '@/api/analysis'
import ChartPanel from '@/components/ChartPanel.vue'

const loading = ref(true)
const errorMessage = ref('')
const data = ref({})

const loadData = async () => {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getJobs()
    data.value = res?.data ?? res ?? {}
  } catch (error) {
    errorMessage.value = error?.response?.data?.message || error.message || '数据加载失败'
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

const cityOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (data.value.cityJobTop || []).map((item) => item.name), axisLabel: { color: '#d8e5ff', rotate: 25 } },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.cityJobTop || []).map((item) => item.value), itemStyle: { color: '#5b8ff9' } }],
}))

const eduOption = computed(() => ({
  tooltip: { trigger: 'item' },
  series: [{ type: 'pie', radius: '65%', data: data.value.educationDistribution || [] }],
}))

const expOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (data.value.experienceDistribution || []).map((item) => item.name), axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.experienceDistribution || []).map((item) => item.value), itemStyle: { color: '#36cfc9' } }],
}))

const salaryOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'category', data: (data.value.categorySalaryAvg || []).map((item) => item.name).reverse(), axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.categorySalaryAvg || []).map((item) => item.value).reverse(), itemStyle: { color: '#f6bd16' } }],
}))

onMounted(loadData)
</script>

<template>
  <el-skeleton v-if="loading" :rows="8" animated class="loading-box" />
  <div v-else-if="errorMessage" class="panel-card"><div class="panel-title">数据加载失败</div><div class="output-box">{{ errorMessage }}</div></div>
  <div v-else class="panel-grid two-cols">
    <div class="panel-card"><div class="panel-title">城市岗位数量分布</div><ChartPanel :option="cityOption" /></div>
    <div class="panel-card"><div class="panel-title">学历要求分布</div><ChartPanel :option="eduOption" /></div>
    <div class="panel-card"><div class="panel-title">经验要求分布</div><ChartPanel :option="expOption" /></div>
    <div class="panel-card"><div class="panel-title">岗位类别平均薪资</div><ChartPanel :option="salaryOption" /></div>
  </div>
</template>
