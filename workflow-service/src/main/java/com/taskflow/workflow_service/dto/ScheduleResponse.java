package com.taskflow.workflow_service.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class ScheduleResponse {

    private UUID scheduleId;
    private UUID workflowId;
    private String workflowName;
    private String cronExpression;
    private String timezone;
    private LocalDateTime nextRunAt;
    private LocalDateTime lastRunAt;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
