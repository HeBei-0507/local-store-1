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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class BigDataTaskServiceImpl implements BigDataTaskService {

    private final AppProperties appProperties;

    public BigDataTaskServiceImpl(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public TaskResultVO refreshBigDataPipeline() {
        return executePipeline(true, true);
    }

    @Override
    public TaskResultVO uploadCsvToHdfs() {
        return executePipeline(true, false);
    }

    @Override
    public TaskResultVO executeHiveAnalysis() {
        return executePipeline(false, true);
    }

    private TaskResultVO executePipeline(boolean uploadCsv, boolean runHive) {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        try (SSHClient sshClient = createClient()) {
            prepareRemoteFiles(sshClient, uploadCsv || runHive);
            StringBuilder output = new StringBuilder();
            String command = "";
            boolean success = true;
            if (uploadCsv) {
                command = buildUploadCommand();
                TaskResultVO result = executeRemoteCommand(sshClient, command);
                output.append("[UPLOAD]\n").append(result.getOutput()).append("\n");
                success = result.isSuccess();
                if (!success) {
                    return TaskResultVO.builder().success(false).command(command).output(output.toString()).build();
                }
            }
            if (runHive) {
                command = buildHiveCommand();
                TaskResultVO result = executeRemoteCommand(sshClient, command);
                output.append("[HIVE]\n").append(result.getOutput());
                success = success && result.isSuccess();
                return TaskResultVO.builder().success(success).command(command).output(output.toString()).build();
            }
            return TaskResultVO.builder().success(success).command(command.isBlank() ? "prepare" : command).output(output.toString()).build();
        } catch (IOException exception) {
            return TaskResultVO.builder()
                    .success(false)
                    .command("pipeline")
                    .output(exception.getMessage())
                    .build();
        }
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
            String hql = Files.readString(new ClassPathResource("bigdata/recruitment_pipeline.hql").getFile().toPath(), StandardCharsets.UTF_8)
                    .replace("__HIVE_DATABASE__", bigdata.getHiveDatabase())
                    .replace("__HDFS_INPUT_DIR__", bigdata.getHdfsInputDir());
            Files.writeString(tempHql, hql, StandardCharsets.UTF_8);
            sftpClient.put(tempHql.toString(), bigdata.getRemoteWorkDir() + "/recruitment_pipeline.hql");
            Files.deleteIfExists(tempHql);
        }
    }

    private String buildUploadCommand() {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        return "hdfs dfs -mkdir -p " + bigdata.getHdfsInputDir() + "/jobs " + bigdata.getHdfsInputDir() + "/candidates " + bigdata.getHdfsInputDir() + "/applications && " +
                "hdfs dfs -put -f " + bigdata.getRemoteWorkDir() + "/input/jobs.csv " + bigdata.getHdfsInputDir() + "/jobs/ && " +
                "hdfs dfs -put -f " + bigdata.getRemoteWorkDir() + "/input/candidates.csv " + bigdata.getHdfsInputDir() + "/candidates/ && " +
                "hdfs dfs -put -f " + bigdata.getRemoteWorkDir() + "/input/applications.csv " + bigdata.getHdfsInputDir() + "/applications/";
    }

    private String buildHiveCommand() {
        AppProperties.Bigdata bigdata = appProperties.getBigdata();
        return bigdata.getHiveCommand() + " -f " + bigdata.getRemoteWorkDir() + "/recruitment_pipeline.hql";
    }

    private TaskResultVO executeRemoteCommand(SSHClient sshClient, String command) throws IOException {
        try (Session session = sshClient.startSession()) {
            Session.Command remoteCommand = session.exec(command);
            String output = new String(remoteCommand.getInputStream().readAllBytes(), StandardCharsets.UTF_8)
                    + new String(remoteCommand.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            remoteCommand.join();
            return TaskResultVO.builder()
                    .success(remoteCommand.getExitStatus() != null && remoteCommand.getExitStatus() == 0)
                    .command(command)
                    .output(output)
                    .build();
        }
    }
}
