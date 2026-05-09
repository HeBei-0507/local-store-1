package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TaskResultVO {
    private String taskId;
    private String status;
    private boolean success;
    private String command;
    private String output;
    private int currentStep;
    private int totalSteps;
    private String currentStage;
}
