package com.taskflow.workflow_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ScheduleCreateRequest {

    @NotBlank(message = "CRON expression is required")
    private String cronExpression;  // e.g., "0 2 * * *"

    @NotBlank(message = "Timezone is required")
    private String timezone;  // e.g., "UTC", "Asia/Kolkata"

    private Integer maxRetries = 3;  // Default 3 retries for jobs
}
