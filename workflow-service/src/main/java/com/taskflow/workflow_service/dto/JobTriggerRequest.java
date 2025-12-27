package com.taskflow.workflow_service.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class JobTriggerRequest {

    @NotNull(message = "Workflow ID is required")
    private UUID workflowId;
}
