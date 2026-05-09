package com.hebei.recruitmentanalysis.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TaskResultVO {
    private boolean success;
    private String command;
    private String output;
}
