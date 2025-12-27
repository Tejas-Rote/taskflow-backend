package com.taskflow.workflow_service.dto;

import com.taskflow.workflow_service.entity.TaskStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class TaskExecutionResponse {

    private UUID id;
    private String taskId;
    private TaskStatus status;
    private Integer attempt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private Integer exitCode;
    private String errorMessage;
    private String output;
}
