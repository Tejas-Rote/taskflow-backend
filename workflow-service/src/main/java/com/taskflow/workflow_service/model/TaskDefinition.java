package com.taskflow.workflow_service.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class TaskDefinition {
    private String name;  // NEW: task name/id
    private String type;
    private String command;
    private List<String> dependsOn = new ArrayList<>();
    private Integer timeoutSeconds = 300; // Default 5 minutes
    private Map<String, String> env = new HashMap<>(); // NEW: environment variables
}
