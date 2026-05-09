package com.hebei.recruitmentanalysis.service.impl;

import com.hebei.recruitmentanalysis.model.vo.CandidateAnalysisVO;
import com.hebei.recruitmentanalysis.model.vo.DashboardDataVO;
import com.hebei.recruitmentanalysis.model.vo.JobAnalysisVO;
import com.hebei.recruitmentanalysis.model.vo.MatchAnalysisVO;
import com.hebei.recruitmentanalysis.repository.AnalysisRepository;
import com.hebei.recruitmentanalysis.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnalysisServiceImpl implements AnalysisService {

    private final AnalysisRepository analysisRepository;

    @Override
    public DashboardDataVO getDashboardData() {
        return DashboardDataVO.builder()
                .summary(analysisRepository.getDashboardSummary())
                .cityJobTop(analysisRepository.topCityJobs(10))
                .categoryDistribution(analysisRepository.categoryDistribution())
                .applicationTrend(analysisRepository.applicationTrend())
                .skillTop(analysisRepository.topSkills(10))
                .build();
    }

    @Override
    public JobAnalysisVO getJobAnalysis() {
        return JobAnalysisVO.builder()
                .cityJobTop(analysisRepository.topCityJobs(10))
                .categoryDistribution(analysisRepository.categoryDistribution())
                .educationDistribution(analysisRepository.educationDistribution())
                .experienceDistribution(analysisRepository.experienceDistribution())
                .categorySalaryAvg(analysisRepository.categorySalaryAvg())
                .companyTypeDistribution(analysisRepository.companyTypeDistribution())
                .build();
    }

    @Override
    public CandidateAnalysisVO getCandidateAnalysis() {
        return CandidateAnalysisVO.builder()
                .genderDistribution(analysisRepository.candidateGenderDistribution())
                .educationDistribution(analysisRepository.candidateEducationDistribution())
                .experienceDistribution(analysisRepository.candidateExperienceDistribution())
                .preferredCityTop(analysisRepository.preferredCityTop(10))
                .preferredCategoryTop(analysisRepository.preferredCategoryTop(10))
                .expectedSalaryRange(analysisRepository.expectedSalaryRange())
                .build();
    }

    @Override
    public MatchAnalysisVO getMatchAnalysis() {
        return MatchAnalysisVO.builder()
                .statusDistribution(analysisRepository.applicationStatusDistribution())
                .scoreDistribution(analysisRepository.matchScoreDistribution())
                .applicationTrend(analysisRepository.applicationTrend())
                .matchRateByCategory(analysisRepository.matchRateByCategory())
                .build();
    }
}
