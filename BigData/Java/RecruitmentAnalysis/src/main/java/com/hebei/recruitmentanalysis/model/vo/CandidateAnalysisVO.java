package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CandidateAnalysisVO {
    private List<NameValueVO> genderDistribution;
    private List<NameValueVO> educationDistribution;
    private List<NameValueVO> experienceDistribution;
    private List<NameValueVO> preferredCityTop;
    private List<NameValueVO> preferredCategoryTop;
    private List<NameValueVO> expectedSalaryRange;
}
