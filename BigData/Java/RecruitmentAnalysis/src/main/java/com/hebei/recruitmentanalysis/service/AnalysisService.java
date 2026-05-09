package com.hebei.recruitmentanalysis.service;

import com.hebei.recruitmentanalysis.model.vo.CandidateAnalysisVO;
import com.hebei.recruitmentanalysis.model.vo.DashboardDataVO;
import com.hebei.recruitmentanalysis.model.vo.JobAnalysisVO;
import com.hebei.recruitmentanalysis.model.vo.MatchAnalysisVO;

public interface AnalysisService {
    DashboardDataVO getDashboardData();

    JobAnalysisVO getJobAnalysis();

    CandidateAnalysisVO getCandidateAnalysis();

    MatchAnalysisVO getMatchAnalysis();
}
