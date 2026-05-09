package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MatchAnalysisVO {
    private List<NameValueVO> statusDistribution;
    private List<NameValueVO> scoreDistribution;
    private List<NameValueVO> applicationTrend;
    private List<NameValueVO> matchRateByCategory;
}
