package com.taskflow.workflow_service.dto;

import lombok.Data;

import java.util.Map;

@Data
public class WorkflowUpdateRequest {

    private String description;
    private Map<String, Object> definition;
    private Boolean enabled;
}
