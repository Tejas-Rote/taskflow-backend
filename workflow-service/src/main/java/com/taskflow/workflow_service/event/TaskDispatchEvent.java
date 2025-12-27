package com.taskflow.workflow_service.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskDispatchEvent {

    private UUID taskId;
    private UUID jobId;
    private UUID workflowId;
    private String taskName;
    private String taskType;  // "shell" or "sql"
    private Map<String, Object> definition;
    private Integer attempt;
    private Integer maxRetries;
    private LocalDateTime timestamp;
}
