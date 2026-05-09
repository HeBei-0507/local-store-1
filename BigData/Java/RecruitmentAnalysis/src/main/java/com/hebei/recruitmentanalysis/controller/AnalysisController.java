package com.hebei.recruitmentanalysis.controller;

import com.hebei.recruitmentanalysis.common.ApiResponse;
import com.hebei.recruitmentanalysis.model.vo.CandidateAnalysisVO;
import com.hebei.recruitmentanalysis.model.vo.DashboardDataVO;
import com.hebei.recruitmentanalysis.model.vo.JobAnalysisVO;
import com.hebei.recruitmentanalysis.model.vo.MatchAnalysisVO;
import com.hebei.recruitmentanalysis.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;

    @GetMapping("/dashboard")
    public ApiResponse<DashboardDataVO> dashboard() {
        return ApiResponse.success(analysisService.getDashboardData());
    }

    @GetMapping("/jobs")
    public ApiResponse<JobAnalysisVO> jobs() {
        return ApiResponse.success(analysisService.getJobAnalysis());
    }

    @GetMapping("/candidates")
    public ApiResponse<CandidateAnalysisVO> candidates() {
        return ApiResponse.success(analysisService.getCandidateAnalysis());
    }

    @GetMapping("/matches")
    public ApiResponse<MatchAnalysisVO> matches() {
        return ApiResponse.success(analysisService.getMatchAnalysis());
    }
}
