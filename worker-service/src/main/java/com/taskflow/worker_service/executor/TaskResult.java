package com.taskflow.worker_service.executor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskResult {
    private boolean success;
    private Integer exitCode;
    private String output;
    private String errorMessage;
    private Long durationMs;
}
