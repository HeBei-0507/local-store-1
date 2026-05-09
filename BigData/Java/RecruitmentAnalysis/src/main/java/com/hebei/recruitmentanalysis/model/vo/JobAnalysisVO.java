package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class JobAnalysisVO {
    private List<NameValueVO> cityJobTop;
    private List<NameValueVO> categoryDistribution;
    private List<NameValueVO> educationDistribution;
    private List<NameValueVO> experienceDistribution;
    private List<NameValueVO> categorySalaryAvg;
    private List<NameValueVO> companyTypeDistribution;
}
