package com.taskflow.workflow_service.controller;

import com.taskflow.workflow_service.dto.ScheduleCreateRequest;
import com.taskflow.workflow_service.dto.ScheduleResponse;
import com.taskflow.workflow_service.dto.ScheduleUpdateRequest;
import com.taskflow.workflow_service.service.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @PostMapping("/workflows/{workflowId}")
    public ResponseEntity<ScheduleResponse> createSchedule(
            @PathVariable UUID workflowId,
            @Valid @RequestBody ScheduleCreateRequest request) {
        ScheduleResponse response = scheduleService.createSchedule(workflowId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{scheduleId}")
    public ResponseEntity<ScheduleResponse> getSchedule(@PathVariable UUID scheduleId) {
        ScheduleResponse response = scheduleService.getSchedule(scheduleId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/workflows/{workflowId}")
    public ResponseEntity<ScheduleResponse> getScheduleByWorkflow(@PathVariable UUID workflowId) {
        ScheduleResponse response = scheduleService.getScheduleByWorkflowId(workflowId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<ScheduleResponse>> listSchedules(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ScheduleResponse> response = scheduleService.listSchedules(pageable);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{scheduleId}")
    public ResponseEntity<ScheduleResponse> updateSchedule(
            @PathVariable UUID scheduleId,
            @Valid @RequestBody ScheduleUpdateRequest request) {
        ScheduleResponse response = scheduleService.updateSchedule(scheduleId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{scheduleId}")
    public ResponseEntity<Void> deleteSchedule(@PathVariable UUID scheduleId) {
        scheduleService.deleteSchedule(scheduleId);
        return ResponseEntity.noContent().build();
    }
}
