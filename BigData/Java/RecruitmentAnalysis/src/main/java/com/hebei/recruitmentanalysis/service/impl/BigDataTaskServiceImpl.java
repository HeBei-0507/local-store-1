package com.hebei.recruitmentanalysis.service.impl;

import com.hebei.recruitmentanalysis.config.AppProperties;
import com.hebei.recruitmentanalysis.model.vo.TaskResultVO;
import com.hebei.recruitmentanalysis.service.BigDataTaskService;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class BigDataTaskServiceImpl implements BigDataTaskService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final AppProperties appProperties;
    private final Map<String, AsyncTaskState> taskStore = new ConcurrentHashMap<>();
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    public BigDataTaskServiceImpl(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public TaskResultVO startRefreshBigDataPipeline() {
        return createAndStartTask(true, true, buildTotalSteps(true, true), "准备执行全流程任务");
    }

    @Override
    public TaskResultVO startUploadCsvToHdfs() {
        return createAndStartTask(true, false, buildTotalSteps(true, false), "准备执行 HDFS 上传任务");
    }

    @Override
    public TaskResultVO startExecuteHiveAnalysis() {
        return createAndStartTask(false, true, buildTotalSteps(false, true), "准备执行 Hive 分析任务");
    }

    @Override
    public TaskResultVO getTaskStatus(String taskId) {
        AsyncTaskState state = taskStore.get(taskId);
        if (state == null) {
            return TaskResultVO.builder()
                    .taskId(taskId)
                    .status("NOT_FOUND")
                    .success(false)
                    .output("未找到对应任务，请重新发起任务。")
                    .currentStep(0)
                    .totalSteps(0)
                    .currentStage("任务不存在")
                    .build();
        }
        synchronized (state) {
            return toResult(state);
        }
    }

    private int buildTotalSteps(boolean uploadCsv, boolean runHive) {
        int steps = 1;
        if (uploadCsv) {
            steps += 1;
        }
        if (runHive) {
            steps += buildHiveSteps().size();
        }
        return steps;
    }

    private TaskResultVO createAndStartTask(boolean uploadCsv, boolean runHive, int totalSteps, String initialStage) {
        String taskId = UUID.randomUUID().toString().replace("-", "");
        AsyncTaskState state = new AsyncTaskState(taskId, totalSteps, initialStage);
        state.appendLog("任务已创建，等待后台执行。");
        taskStore.put(taskId, state);
        executorService.submit(() -> runTask(taskId, uploadCsv, runHive));
        return toResult(state);
    }

    private void runTask(String taskId, boolean uploadCsv, boolean runHive) {
        AsyncTaskState state = taskStore.get(taskId);
        if (state == null) {
            return;
        }
        synchronized (state) {
            state.status = "RUNNING";
            state.success = false;
            state.appendLog("后台任务开始执行。");
        }

        try (SSHClient sshClient = createClient()) {
            int stepIndex = 1;
            synchronized (state) {
                state.currentStep = stepIndex;
                state.currentStage = "准备远程文件";
                state.appendLog("[" + stepIndex + "/" + state.totalSteps + "] 准备远程目录并上传脚本/数据文件。");
            }
            prepareRemoteFiles(sshClient, uploadCsv || runHive);
            synchronized (state) {
                state.appendLog("远程文件准备完成。");
            }

            if (uploadCsv) {
                stepIndex += 1;
                synchronized (state) {
                    state.currentStep = stepIndex;
                    state.currentStage = "上传 CSV 到 HDFS";
                    state.command = buildUploadCommand();
                    state.appendLog("[" + stepIndex + "/" + state.totalSteps + "] 开始上传 CSV 到 HDFS。");
                    state.appendLog("命令：" + state.command);
                }
                TaskResultVO uploadResult = executeRemoteCommand(sshClient, buildUploadCommand());
                synchronized (state) {
                    state.command = uploadResult.getCommand();
                    state.appendLog(uploadResult.getOutput());
                    if (!uploadResult.isSuccess()) {
                        failTask(state, "HDFS 上传失败");
                        return;
                    }
                    state.appendLog("HDFS 上传完成。");
                }
            }

            if (runHive) {
                List<HiveStep> hiveSteps = buildHiveSteps();
                for (HiveStep hiveStep : hiveSteps) {
                    stepIndex += 1;
                    synchronized (state) {
                        state.currentStep = stepIndex;
                        state.currentStage = hiveStep.stage();
                        state.appendLog("[" + stepIndex + "/" + state.totalSteps + "] 开始执行：" + hiveStep.stage());
                    }
                    TaskResultVO hiveResult = executeHiveStep(sshClient, hiveStep);
                    synchronized (state) {
                        state.command = hiveResult.getCommand();
                        state.appendLog("命令：" + hiveResult.getCommand());
                        state.appendLog(hiveResult.getOutput());
                        if (!hiveResult.isSuccess()) {
                            failTask(state, hiveStep.stage() + "失败");
                            return;
                        }
                        state.appendLog(hiveStep.stage() + "完成。");
                    }
                }
            }

            synchronized (state) {
                state.status = "SUCCESS";
                state.success = true;
                state.currentStage = "任务完成";
                state.currentStep = state.totalSteps;
                state.appendLog("任务执行成功。\n");
            }
        } catch (Exception exception) {
            synchronized (state) {
                state.command = state.command == null ? "pipeline" : state.command;
                state.appendLog("执行异常：" + exception.getMessage());
                failTask(state, "任务执行异常");
            }
        }
    }

    private void failTask(AsyncTaskState state, String stage) {
        state.status = "FAILED";
        state.success = false;
        state.currentStage = stage;
        state.appendLog(stage + "。\n");
    }

    private SSHClient createClient() throws IOException {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        SSHClient sshClient = new SSHClient();
        sshClient.addHostKeyVerifier(new PromiscuousVerifier());
        sshClient.connect(bigdata.getRemoteHost(), bigdata.getRemotePort());
        sshClient.authPassword(bigdata.getRemoteUsername(), bigdata.getRemotePassword());
        return sshClient;
    }

    private void prepareRemoteFiles(SSHClient sshClient, boolean needFiles) throws IOException {
        if (!needFiles) {
            return;
        }
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        executeRemoteCommand(sshClient, "mkdir -p " + bigdata.getRemoteWorkDir() + "/input");
        try (SFTPClient sftpClient = sshClient.newSFTPClient()) {
            Path dataDir = Path.of(appProperties.getDataDir()).normalize();
            if (Files.exists(dataDir.resolve("jobs.csv"))) {
                sftpClient.put(dataDir.resolve("jobs.csv").toString(), bigdata.getRemoteWorkDir() + "/input/jobs.csv");
                sftpClient.put(dataDir.resolve("candidates.csv").toString(), bigdata.getRemoteWorkDir() + "/input/candidates.csv");
                sftpClient.put(dataDir.resolve("applications.csv").toString(), bigdata.getRemoteWorkDir() + "/input/applications.csv");
            }
            Path tempHql = Files.createTempFile("recruitment_pipeline", ".hql");
            String hql = loadPipelineScript()
                    .replace("__HIVE_DATABASE__", bigdata.getHiveDatabase())
                    .replace("__HDFS_INPUT_DIR__", bigdata.getHdfsInputDir());
            Files.writeString(tempHql, hql, StandardCharsets.UTF_8);
            sftpClient.put(tempHql.toString(), bigdata.getRemoteWorkDir() + "/recruitment_pipeline.hql");
            Files.deleteIfExists(tempHql);
        }
    }

    private String loadPipelineScript() throws IOException {
        ClassPathResource resource = new ClassPathResource("bigdata/recruitment_pipeline.hql");
        try (InputStream inputStream = resource.getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private List<HiveStep> buildHiveSteps() {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        String database = bigdata.getHiveDatabase();
        String inputDir = bigdata.getHdfsInputDir();
        List<HiveStep> steps = new ArrayList<>();

        steps.add(new HiveStep("01_create_database", "创建数据库", statement(
                "CREATE DATABASE IF NOT EXISTS " + database
        )));

        steps.add(new HiveStep("02_ods_jobs", "创建 ODS 表 ods_jobs", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ods_jobs",
                "CREATE EXTERNAL TABLE ods_jobs ( job_id STRING, job_title STRING, job_category STRING, company_name STRING, company_size STRING, company_type STRING, city STRING, education STRING, experience STRING, salary_min INT, salary_max INT, salary_avg INT, skills STRING, job_description STRING, requirements_text STRING, publish_date STRING, views INT, applications INT ) ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde' WITH SERDEPROPERTIES (\"separatorChar\" = \",\", \"quoteChar\" = \"\\\"\") STORED AS TEXTFILE LOCATION '" + inputDir + "/jobs' TBLPROPERTIES ('skip.header.line.count'='1')"
        )));

        steps.add(new HiveStep("03_ods_candidates", "创建 ODS 表 ods_candidates", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ods_candidates",
                "CREATE EXTERNAL TABLE ods_candidates ( candidate_id STRING, name STRING, age INT, gender STRING, education STRING, experience STRING, current_city STRING, preferred_cities STRING, preferred_categories STRING, skills STRING, expected_salary_min INT, expected_salary_max INT, expected_salary_avg INT, self_introduction STRING, registration_date STRING ) ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde' WITH SERDEPROPERTIES (\"separatorChar\" = \",\", \"quoteChar\" = \"\\\"\") STORED AS TEXTFILE LOCATION '" + inputDir + "/candidates' TBLPROPERTIES ('skip.header.line.count'='1')"
        )));

        steps.add(new HiveStep("04_ods_applications", "创建 ODS 表 ods_applications", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ods_applications",
                "CREATE EXTERNAL TABLE ods_applications ( application_id STRING, job_id STRING, candidate_id STRING, application_date STRING, skill_match_score DOUBLE, salary_match_score DOUBLE, education_match_score DOUBLE, experience_match_score DOUBLE, total_match_score DOUBLE, is_matched INT, status STRING ) ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde' WITH SERDEPROPERTIES (\"separatorChar\" = \",\", \"quoteChar\" = \"\\\"\") STORED AS TEXTFILE LOCATION '" + inputDir + "/applications' TBLPROPERTIES ('skip.header.line.count'='1')"
        )));

        steps.add(new HiveStep("05_ads_city_job_count", "统计 ads_city_job_count", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ads_city_job_count",
                "CREATE TABLE ads_city_job_count AS SELECT city, COUNT(1) AS job_count FROM ods_jobs GROUP BY city"
        )));

        steps.add(new HiveStep("06_ads_skill_top", "统计 ads_skill_top", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ads_skill_top",
                "CREATE TABLE ads_skill_top AS SELECT TRIM(skill) AS skill, COUNT(1) AS skill_count FROM ods_jobs LATERAL VIEW explode(split(skills, ',')) tmp AS skill GROUP BY TRIM(skill) ORDER BY skill_count DESC"
        )));

        steps.add(new HiveStep("07_ads_category_salary_avg", "统计 ads_category_salary_avg", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ads_category_salary_avg",
                "CREATE TABLE ads_category_salary_avg AS SELECT job_category, ROUND(AVG(salary_avg), 2) AS avg_salary FROM ods_jobs GROUP BY job_category"
        )));

        steps.add(new HiveStep("08_ads_application_trend", "统计 ads_application_trend", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ads_application_trend",
                "CREATE TABLE ads_application_trend AS SELECT application_date, COUNT(1) AS total_count FROM ods_applications GROUP BY application_date"
        )));

        steps.add(new HiveStep("09_ads_match_rate", "统计 ads_match_rate", statement(
                "USE " + database,
                "DROP TABLE IF EXISTS ads_match_rate",
                "CREATE TABLE ads_match_rate AS SELECT j.job_category, COUNT(1) AS total_count, SUM(CASE WHEN a.is_matched = 1 THEN 1 ELSE 0 END) AS matched_count, ROUND(SUM(CASE WHEN a.is_matched = 1 THEN 1 ELSE 0 END) / COUNT(1), 4) AS match_rate FROM ods_applications a JOIN ods_jobs j ON a.job_id = j.job_id GROUP BY j.job_category"
        )));

        return steps;
    }

    private String statement(String... sqlParts) {
        StringBuilder builder = new StringBuilder();
        builder.append("SET hive.exec.mode.local.auto=true;\n");
        builder.append("SET mapreduce.framework.name=local;\n");
        for (String sqlPart : sqlParts) {
            builder.append(sqlPart.trim()).append(";\n");
        }
        return builder.toString();
    }

    private TaskResultVO executeHiveStep(SSHClient sshClient, HiveStep hiveStep) throws IOException {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        String hqlDir = bigdata.getRemoteWorkDir() + "/hql";
        executeRemoteCommand(sshClient, "mkdir -p " + hqlDir);
        String remoteFile = hqlDir + "/" + hiveStep.fileName() + ".hql";
        Path tempHql = Files.createTempFile(hiveStep.fileName(), ".hql");
        Files.writeString(tempHql, hiveStep.hql(), StandardCharsets.UTF_8);
        try (SFTPClient sftpClient = sshClient.newSFTPClient()) {
            sftpClient.put(tempHql.toString(), remoteFile);
        } finally {
            Files.deleteIfExists(tempHql);
        }
        String command = appProperties.getBigdata().getHiveCommand() + " -f " + remoteFile;
        return executeRemoteCommand(sshClient, command);
    }

    private String buildUploadCommand() {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        String hdfsCommand = bigdata.getHdfsCommand();
        return hdfsCommand + " dfs -mkdir -p " + bigdata.getHdfsInputDir() + "/jobs " + bigdata.getHdfsInputDir() + "/candidates " + bigdata.getHdfsInputDir() + "/applications && " +
                hdfsCommand + " dfs -put -f " + bigdata.getRemoteWorkDir() + "/input/jobs.csv " + bigdata.getHdfsInputDir() + "/jobs/ && " +
                hdfsCommand + " dfs -put -f " + bigdata.getRemoteWorkDir() + "/input/candidates.csv " + bigdata.getHdfsInputDir() + "/candidates/ && " +
                hdfsCommand + " dfs -put -f " + bigdata.getRemoteWorkDir() + "/input/applications.csv " + bigdata.getHdfsInputDir() + "/applications/";
    }

    private String buildHiveCommand() {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        return bigdata.getHiveCommand() + " -f " + bigdata.getRemoteWorkDir() + "/recruitment_pipeline.hql";
    }

    private TaskResultVO executeRemoteCommand(SSHClient sshClient, String command) throws IOException {
        try (Session session = sshClient.startSession()) {
            String wrappedCommand = "bash -lc \"" + command.replace("\\", "\\\\").replace("\"", "\\\"") + " 2>&1\"";
            Session.Command remoteCommand = session.exec(wrappedCommand);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            remoteCommand.getInputStream().transferTo(outputStream);
            remoteCommand.join(10, TimeUnit.MINUTES);
            String output = outputStream.toString(StandardCharsets.UTF_8);
            Integer exitStatus = remoteCommand.getExitStatus();
            boolean success = exitStatus != null && exitStatus == 0;
            if (exitStatus == null) {
                success = false;
                output = output + System.lineSeparator() + "命令执行超时或未正常返回退出码。";
            }
            return TaskResultVO.builder()
                    .success(success)
                    .command(command)
                    .output(output)
                    .build();
        }
    }

    private TaskResultVO toResult(AsyncTaskState state) {
        return TaskResultVO.builder()
                .taskId(state.taskId)
                .status(state.status)
                .success(state.success)
                .command(state.command == null ? "" : state.command)
                .output(state.output.toString())
                .currentStep(state.currentStep)
                .totalSteps(state.totalSteps)
                .currentStage(state.currentStage)
                .build();
    }

    private static final class AsyncTaskState {
        private final String taskId;
        private final int totalSteps;
        private final StringBuilder output = new StringBuilder();
        private String status = "PENDING";
        private boolean success = false;
        private String command = "";
        private int currentStep = 0;
        private String currentStage;

        private AsyncTaskState(String taskId, int totalSteps, String currentStage) {
            this.taskId = taskId;
            this.totalSteps = totalSteps;
            this.currentStage = currentStage;
        }

        private void appendLog(String message) {
            output.append('[')
                    .append(LocalDateTime.now().format(TIME_FORMATTER))
                    .append("] ")
                    .append(message)
                    .append(System.lineSeparator());
        }
    }

    private record HiveStep(String fileName, String stage, String hql) {
    }
}
