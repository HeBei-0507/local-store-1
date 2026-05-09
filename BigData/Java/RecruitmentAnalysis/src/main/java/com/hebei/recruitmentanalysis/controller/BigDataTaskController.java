package com.hebei.recruitmentanalysis.controller;

import com.hebei.recruitmentanalysis.common.ApiResponse;
import com.hebei.recruitmentanalysis.model.vo.TaskResultVO;
import com.hebei.recruitmentanalysis.service.BigDataTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class BigDataTaskController {

    private final BigDataTaskService bigDataTaskService;

    @PostMapping("/refresh")
    public ApiResponse<TaskResultVO> refresh() {
        return ApiResponse.success("大数据分析任务已启动", bigDataTaskService.startRefreshBigDataPipeline());
    }

    @PostMapping("/upload")
    public ApiResponse<TaskResultVO> upload() {
        return ApiResponse.success("HDFS 上传任务已启动", bigDataTaskService.startUploadCsvToHdfs());
    }

    @PostMapping("/hive")
    public ApiResponse<TaskResultVO> hive() {
        return ApiResponse.success("Hive 分析任务已启动", bigDataTaskService.startExecuteHiveAnalysis());
    }

    @GetMapping("/{taskId}")
    public ApiResponse<TaskResultVO> taskStatus(@PathVariable String taskId) {
        return ApiResponse.success(bigDataTaskService.getTaskStatus(taskId));
    }
}
