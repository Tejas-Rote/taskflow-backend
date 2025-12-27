package com.taskflow.workflow_service.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
public class WorkflowResponse {

    private UUID id;
    private String name;
    private String description;
    private Map<String, Object> definition;
    private Integer version;
    private Boolean enabled;
    private UUID createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
