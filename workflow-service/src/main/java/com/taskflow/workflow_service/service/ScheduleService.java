package com.taskflow.workflow_service.service;

import com.taskflow.workflow_service.dto.ScheduleCreateRequest;
import com.taskflow.workflow_service.dto.ScheduleResponse;
import com.taskflow.workflow_service.dto.ScheduleUpdateRequest;
import com.taskflow.workflow_service.entity.Schedule;
import com.taskflow.workflow_service.entity.Workflow;
import com.taskflow.workflow_service.repository.ScheduleRepository;
import com.taskflow.workflow_service.repository.WorkflowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final WorkflowRepository workflowRepository;

    @Transactional
    public ScheduleResponse createSchedule(UUID workflowId, ScheduleCreateRequest request) {
        // Check if workflow exists
        Workflow workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + workflowId));

        if (!workflow.getEnabled()) {
            throw new IllegalArgumentException("Cannot schedule a disabled workflow");
        }

        // Check if workflow already has a schedule
        if (scheduleRepository.existsByWorkflowId(workflowId)) {
            throw new IllegalArgumentException("Workflow already has a schedule. Delete existing schedule first.");
        }

        // Validate CRON expression
        validateCronExpression(request.getCronExpression());

        // Create schedule
        Schedule schedule = new Schedule();
        schedule.setWorkflow(workflow);
        schedule.setCronExpression(request.getCronExpression());
        schedule.setTimezone(request.getTimezone());
        schedule.setIsActive(true);
        schedule.setNextRunAt(calculateNextRun(request.getCronExpression(), request.getTimezone()));

        Schedule saved = scheduleRepository.save(schedule);
        log.info("Created schedule for workflow: {} with CRON: {}", workflow.getName(), request.getCronExpression());

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public ScheduleResponse getSchedule(UUID scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found: " + scheduleId));
        return mapToResponse(schedule);
    }

    @Transactional(readOnly = true)
    public ScheduleResponse getScheduleByWorkflowId(UUID workflowId) {
        Schedule schedule = scheduleRepository.findByWorkflowId(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("No schedule found for workflow: " + workflowId));
        return mapToResponse(schedule);
    }

    @Transactional(readOnly = true)
    public Page<ScheduleResponse> listSchedules(Pageable pageable) {
        return scheduleRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    @Transactional
    public ScheduleResponse updateSchedule(UUID scheduleId, ScheduleUpdateRequest request) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found: " + scheduleId));

        boolean recalculateNextRun = false;

        if (request.getCronExpression() != null) {
            validateCronExpression(request.getCronExpression());
            schedule.setCronExpression(request.getCronExpression());
            recalculateNextRun = true;
        }

        if (request.getTimezone() != null) {
            schedule.setTimezone(request.getTimezone());
            recalculateNextRun = true;
        }

        if (request.getIsActive() != null) {
            schedule.setIsActive(request.getIsActive());
        }

        // Recalculate next run time if CRON or timezone changed
        if (recalculateNextRun) {
            schedule.setNextRunAt(calculateNextRun(schedule.getCronExpression(), schedule.getTimezone()));
        }

        Schedule updated = scheduleRepository.save(schedule);
        log.info("Updated schedule: {}", scheduleId);

        return mapToResponse(updated);
    }

    @Transactional
    public void deleteSchedule(UUID scheduleId) {
        if (!scheduleRepository.existsById(scheduleId)) {
            throw new IllegalArgumentException("Schedule not found: " + scheduleId);
        }

        scheduleRepository.deleteById(scheduleId);
        log.info("Deleted schedule: {}", scheduleId);
    }

    // Helper methods

    private void validateCronExpression(String cronExpression) {
        try {
            CronExpression.parse(cronExpression);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid CRON expression: " + cronExpression + ". Error: " + e.getMessage());
        }
    }

    private LocalDateTime calculateNextRun(String cronExpression, String timezone) {
        try {
            CronExpression cron = CronExpression.parse(cronExpression);
            ZonedDateTime now = ZonedDateTime.now(ZoneId.of(timezone));
            ZonedDateTime next = cron.next(now);

            if (next == null) {
                throw new IllegalArgumentException("CRON expression does not have a next execution time");
            }

            return next.toLocalDateTime();
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to calculate next run time: " + e.getMessage());
        }
    }

    private ScheduleResponse mapToResponse(Schedule schedule) {
        ScheduleResponse response = new ScheduleResponse();
        response.setScheduleId(schedule.getId());
        response.setWorkflowId(schedule.getWorkflow().getId());
        response.setWorkflowName(schedule.getWorkflow().getName());
        response.setCronExpression(schedule.getCronExpression());
        response.setTimezone(schedule.getTimezone());
        response.setNextRunAt(schedule.getNextRunAt());
        response.setLastRunAt(schedule.getLastRunAt());
        response.setIsActive(schedule.getIsActive());
        response.setCreatedAt(schedule.getCreatedAt());
        response.setUpdatedAt(schedule.getUpdatedAt());
        return response;
    }
}
