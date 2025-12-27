package com.taskflow.workflow_service.entity;

public enum JobStatus {
    PENDING,   // Created but not started
    RUNNING,   // Currently executing
    SUCCESS,   // Completed successfully
    FAILED,    // Completed with errors, no more retries
    RETRY      // NEW: Failed but will retry
}
