package com.taskflow.workflow_service.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskCompletedEvent {

    private UUID taskId;
    private UUID jobId;
    private String status;  // "SUCCESS" or "FAILED"
    private Integer exitCode;
    private String output;
    private String errorMessage;
    private Long durationMs;
    private LocalDateTime completedAt;
}
