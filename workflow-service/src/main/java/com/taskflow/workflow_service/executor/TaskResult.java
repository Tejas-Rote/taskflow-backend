package com.taskflow.workflow_service.executor;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TaskResult {
    private boolean success;
    private Integer exitCode;
    private String output;
    private String errorMessage;

    public static TaskResult success(String output) {
        return TaskResult.builder()
                .success(true)
                .exitCode(0)
                .output(output)
                .build();
    }

    public static TaskResult failed(String errorMessage) {
        return TaskResult.builder()
                .success(false)
                .errorMessage(errorMessage)
                .build();
    }

    public static TaskResult failed(int exitCode, String output) {
        return TaskResult.builder()
                .success(false)
                .exitCode(exitCode)
                .errorMessage("Exit code: " + exitCode)
                .output(output)
                .build();
    }
}
