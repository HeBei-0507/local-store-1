package com.hebei.recruitmentanalysis.service;

import com.hebei.recruitmentanalysis.model.vo.TaskResultVO;

public interface BigDataTaskService {
    TaskResultVO startRefreshBigDataPipeline();

    TaskResultVO startUploadCsvToHdfs();

    TaskResultVO startExecuteHiveAnalysis();

    TaskResultVO getTaskStatus(String taskId);
}
