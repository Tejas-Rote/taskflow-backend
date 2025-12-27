package com.taskflow.workflow_service.executor;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class TaskContext {
    private UUID jobId;
    private String taskId;
    private String workflowName;
}
