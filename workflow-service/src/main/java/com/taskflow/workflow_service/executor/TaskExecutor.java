package com.taskflow.workflow_service.executor;

import com.taskflow.workflow_service.model.TaskDefinition;

public interface TaskExecutor {

    /**
     * Check if this executor supports the given task type
     */
    boolean supports(String type);

    /**
     * Execute the task and return result
     */
    TaskResult execute(TaskContext context, TaskDefinition definition);
}
