<script setup>
import { computed, onMounted, ref } from 'vue'
import { getCandidates } from '@/api/analysis'
import ChartPanel from '@/components/ChartPanel.vue'

const loading = ref(true)
const data = ref({})

const loadData = async () => {
  loading.value = true
  const res = await getCandidates()
  data.value = res.data
  loading.value = false
}

const genderOption = computed(() => ({
  tooltip: { trigger: 'item' },
  series: [{ type: 'pie', radius: ['35%', '68%'], data: data.value.genderDistribution || [] }],
}))

const eduOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (data.value.educationDistribution || []).map((item) => item.name), axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.educationDistribution || []).map((item) => item.value), itemStyle: { color: '#7b61ff' } }],
}))

const cityOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'category', data: (data.value.preferredCityTop || []).map((item) => item.name).reverse(), axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.preferredCityTop || []).map((item) => item.value).reverse(), itemStyle: { color: '#40a9ff' } }],
}))

const salaryOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: (data.value.expectedSalaryRange || []).map((item) => item.name), axisLabel: { color: '#d8e5ff' } },
  yAxis: { type: 'value', axisLabel: { color: '#d8e5ff' } },
  series: [{ type: 'bar', data: (data.value.expectedSalaryRange || []).map((item) => item.value), itemStyle: { color: '#13c2c2' } }],
}))

onMounted(loadData)
</script>

<template>
  <el-skeleton v-if="loading" :rows="8" animated class="loading-box" />
  <div v-else class="panel-grid two-cols">
    <div class="panel-card">
      <div class="panel-title">性别分布</div>
      <ChartPanel :option="genderOption" />
    </div>
    <div class="panel-card">
      <div class="panel-title">学历分布</div>
      <ChartPanel :option="eduOption" />
    </div>
    <div class="panel-card">
      <div class="panel-title">意向城市 Top10</div>
      <ChartPanel :option="cityOption" />
    </div>
    <div class="panel-card">
      <div class="panel-title">期望薪资区间</div>
      <ChartPanel :option="salaryOption" />
    </div>
  </div>
</template>
