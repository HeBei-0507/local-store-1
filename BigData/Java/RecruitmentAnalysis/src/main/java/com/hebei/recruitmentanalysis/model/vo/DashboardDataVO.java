package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DashboardDataVO {
    private DashboardSummaryVO summary;
    private List<NameValueVO> cityJobTop;
    private List<NameValueVO> categoryDistribution;
    private List<NameValueVO> applicationTrend;
    private List<NameValueVO> skillTop;
}
