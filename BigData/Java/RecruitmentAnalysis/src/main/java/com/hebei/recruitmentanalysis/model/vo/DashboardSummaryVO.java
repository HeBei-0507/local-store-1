package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DashboardSummaryVO {
    private long jobCount;
    private long candidateCount;
    private long applicationCount;
    private long matchedCount;
    private double averageSalary;
    private double averageMatchScore;
    private long cityCount;
    private long companyCount;
}
