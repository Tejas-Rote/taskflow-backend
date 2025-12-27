package com.taskflow.workflow_service.dto;

import com.taskflow.workflow_service.entity.JobStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class JobResponse {

    private UUID jobId;
    private UUID workflowId;
    private String workflowName;
    private JobStatus status;
    private LocalDateTime scheduledAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private Integer retryCount;
    private LocalDateTime createdAt;
    private List<TaskExecutionResponse> tasks;
}
