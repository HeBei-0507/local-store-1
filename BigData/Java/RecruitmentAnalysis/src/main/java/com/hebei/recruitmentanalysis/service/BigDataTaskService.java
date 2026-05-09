package com.hebei.recruitmentanalysis.service;

import com.hebei.recruitmentanalysis.model.vo.TaskResultVO;

public interface BigDataTaskService {
    TaskResultVO refreshBigDataPipeline();

    TaskResultVO uploadCsvToHdfs();

    TaskResultVO executeHiveAnalysis();
}
