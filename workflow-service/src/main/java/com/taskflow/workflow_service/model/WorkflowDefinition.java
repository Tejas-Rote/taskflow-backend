package com.taskflow.workflow_service.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class WorkflowDefinition {
    private Map<String, TaskDefinition> tasks = new HashMap<>();

    // Convert map-based tasks to list for easier iteration
    public List<TaskDefinition> getTasksList() {
        List<TaskDefinition> taskList = new ArrayList<>();
        for (Map.Entry<String, TaskDefinition> entry : tasks.entrySet()) {
            TaskDefinition task = entry.getValue();
            task.setName(entry.getKey());  // Set task name from map key
            taskList.add(task);
        }
        return taskList;
    }
}
