package com.hebei.recruitmentanalysis.repository;

import com.hebei.recruitmentanalysis.model.vo.DashboardSummaryVO;
import com.hebei.recruitmentanalysis.model.vo.NameValueVO;

import java.util.List;

public interface AnalysisRepository {
    DashboardSummaryVO getDashboardSummary();

    List<NameValueVO> topCityJobs(int limit);

    List<NameValueVO> categoryDistribution();

    List<NameValueVO> applicationTrend();

    List<NameValueVO> topSkills(int limit);

    List<NameValueVO> educationDistribution();

    List<NameValueVO> experienceDistribution();

    List<NameValueVO> categorySalaryAvg();

    List<NameValueVO> companyTypeDistribution();

    List<NameValueVO> candidateGenderDistribution();

    List<NameValueVO> candidateEducationDistribution();

    List<NameValueVO> candidateExperienceDistribution();

    List<NameValueVO> preferredCityTop(int limit);

    List<NameValueVO> preferredCategoryTop(int limit);

    List<NameValueVO> expectedSalaryRange();

    List<NameValueVO> applicationStatusDistribution();

    List<NameValueVO> matchScoreDistribution();

    List<NameValueVO> matchRateByCategory();
}
