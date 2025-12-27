package com.taskflow.workflow_service.controller;

import com.taskflow.workflow_service.dto.JobTriggerRequest;
import com.taskflow.workflow_service.dto.JobResponse;
import com.taskflow.workflow_service.service.JobExecutionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
@Slf4j
public class JobController {

    private final JobExecutionService jobExecutionService;

    @PostMapping
    public ResponseEntity<JobResponse> triggerJob(@Valid @RequestBody JobTriggerRequest request) {
        log.info("Triggering job for workflow: {}", request.getWorkflowId());
        JobResponse response = jobExecutionService.triggerJob(request.getWorkflowId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobResponse> getJob(@PathVariable UUID jobId) {
        log.info("Getting job details: {}", jobId);
        JobResponse response = jobExecutionService.getJobDetails(jobId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<JobResponse>> listJobs(
            @RequestParam(required = false) String status) {
        log.info("Listing jobs with status filter: {}", status);
        List<JobResponse> jobs = jobExecutionService.listJobs(status);
        return ResponseEntity.ok(jobs);
    }
}
