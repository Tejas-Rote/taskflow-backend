package com.taskflow.workflow_service.dto;

import lombok.Data;

@Data
public class ScheduleUpdateRequest {

    private String cronExpression;
    private String timezone;
    private Boolean isActive;
}
