package com.taskflow.workflow_service.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class TaskDefinition {
    private String name;
    private String type;
    private String command;  // For shell tasks
    private String query;    // NEW: For SQL tasks
    private String datasource; // NEW: For SQL tasks (optional, defaults to "default")
    private List<String> dependsOn = new ArrayList<>();
    private Integer timeoutSeconds = 300;
    private Map<String, String> env = new HashMap<>();
}
