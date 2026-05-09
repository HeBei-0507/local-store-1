<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { refreshPipeline, runHiveAnalysis, uploadToHdfs } from '@/api/analysis'

const loading = ref(false)
const output = ref('点击下方按钮后，可通过 Spring Boot 远程连接 node1，执行 HDFS 上传与 Hive 分析任务。')

const runTask = async (executor) => {
  loading.value = true
  try {
    const res = await executor()
    output.value = `命令：${res.data.command}\n\n执行结果：${res.data.output}`
    ElMessage.success(res.message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="task-grid">
    <div class="task-card">
      <h3 class="panel-title">CSV 上传到 HDFS</h3>
      <p class="task-desc">把原始岗位、求职者、投递数据上传到 HDFS 指定目录。</p>
      <div class="task-actions">
        <el-button type="primary" :loading="loading" @click="runTask(uploadToHdfs)">执行上传</el-button>
      </div>
    </div>
    <div class="task-card">
      <h3 class="panel-title">执行 Hive 统计</h3>
      <p class="task-desc">在 Hive 中建库建表并生成城市、技能、薪资、匹配率等分析结果。</p>
      <div class="task-actions">
        <el-button type="success" :loading="loading" @click="runTask(runHiveAnalysis)">执行分析</el-button>
      </div>
    </div>
    <div class="task-card">
      <h3 class="panel-title">一键刷新全流程</h3>
      <p class="task-desc">依次执行上传和 Hive 分析，适合答辩演示完整大数据处理链路。</p>
      <div class="task-actions">
        <el-button type="warning" :loading="loading" @click="runTask(refreshPipeline)">一键刷新</el-button>
      </div>
    </div>
  </div>
  <div class="panel-card">
    <div class="panel-title">任务输出</div>
    <div class="output-box">{{ output }}</div>
  </div>
</template>
