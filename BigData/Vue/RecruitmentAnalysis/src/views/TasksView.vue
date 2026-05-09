<script setup>
import { onBeforeUnmount, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getTaskStatus, refreshPipeline, runHiveAnalysis, uploadToHdfs } from '@/api/analysis'

const loading = ref(false)
const output = ref(
  '点击下方按钮后，可通过 Spring Boot 远程连接 node1，异步执行 HDFS 上传与 Hive 分析任务。',
)
const currentTaskId = ref('')
const currentStage = ref('')
const currentProgress = ref('')
let pollTimer = null

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

const renderTaskState = (task) => {
  currentTaskId.value = task.taskId || ''
  currentStage.value = task.currentStage || ''
  currentProgress.value = task.totalSteps
    ? `${task.currentStep || 0}/${task.totalSteps}`
    : ''

  const lines = []
  if (task.taskId) {
    lines.push(`任务ID：${task.taskId}`)
  }
  if (task.status) {
    lines.push(`任务状态：${task.status}`)
  }
  if (task.currentStage) {
    lines.push(`当前阶段：${task.currentStage}`)
  }
  if (task.totalSteps) {
    lines.push(`执行进度：${task.currentStep || 0}/${task.totalSteps}`)
  }
  if (task.command) {
    lines.push(`当前命令：${task.command}`)
  }
  lines.push('', '任务输出：', task.output || '暂无输出')
  output.value = lines.join('\n')
}

const pollTask = async (taskId) => {
  try {
    const res = await getTaskStatus(taskId)
    const task = res.data
    renderTaskState(task)

    if (task.status === 'SUCCESS') {
      loading.value = false
      stopPolling()
      ElMessage.success('任务执行完成')
    } else if (task.status === 'FAILED' || task.status === 'NOT_FOUND') {
      loading.value = false
      stopPolling()
      ElMessage.error(task.status === 'NOT_FOUND' ? '任务不存在' : '任务执行失败，请查看下方输出')
    }
  } catch (error) {
    loading.value = false
    stopPolling()
    const message = error?.response?.data?.message || error?.message || '任务状态查询失败'
    output.value = `执行异常：${message}`
    ElMessage.error(message)
  }
}

const startPolling = (taskId) => {
  stopPolling()
  pollTask(taskId)
  pollTimer = setInterval(() => pollTask(taskId), 2000)
}

const runTask = async (executor) => {
  loading.value = true
  currentTaskId.value = ''
  currentStage.value = ''
  currentProgress.value = ''
  output.value = '任务已提交，正在等待后台执行...'

  try {
    const res = await executor()
    const task = res.data
    renderTaskState(task)
    ElMessage.success(res.message)
    if (task?.taskId) {
      startPolling(task.taskId)
    } else {
      loading.value = false
      ElMessage.error('未获取到任务ID')
    }
  } catch (error) {
    loading.value = false
    const message = error?.response?.data?.message || error?.message || '任务执行失败'
    output.value = `执行异常：${message}`
    ElMessage.error(message)
  }
}

onBeforeUnmount(() => {
  stopPolling()
})
</script>

<template>
  <div class="task-grid">
    <div class="task-card">
      <h3 class="panel-title">CSV 上传到 HDFS</h3>
      <p class="task-desc">把原始岗位、求职者、投递数据上传到 HDFS 指定目录。</p>
      <div class="task-actions">
        <el-button type="primary" :loading="loading" @click="runTask(uploadToHdfs)"
          >执行上传</el-button
        >
      </div>
    </div>
    <div class="task-card">
      <h3 class="panel-title">执行 Hive 统计</h3>
      <p class="task-desc">在 Hive 中建库建表并生成城市、技能、薪资、匹配率等分析结果。</p>
      <div class="task-actions">
        <el-button type="success" :loading="loading" @click="runTask(runHiveAnalysis)"
          >执行分析</el-button
        >
      </div>
    </div>
    <div class="task-card">
      <h3 class="panel-title">一键刷新全流程</h3>
      <p class="task-desc">依次执行上传和 Hive 分析，适合答辩演示完整大数据处理链路。</p>
      <div class="task-actions">
        <el-button type="warning" :loading="loading" @click="runTask(refreshPipeline)"
          >一键刷新</el-button
        >
      </div>
    </div>
  </div>
  <div class="panel-card">
    <div class="panel-title">任务输出</div>
    <div class="output-box">{{ output }}</div>
  </div>
</template>
