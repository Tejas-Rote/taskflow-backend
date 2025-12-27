package com.taskflow.workflow_service.controller;

import com.taskflow.workflow_service.dto.JobResponse;
import com.taskflow.workflow_service.dto.WorkflowCreateRequest;
import com.taskflow.workflow_service.dto.WorkflowResponse;
import com.taskflow.workflow_service.dto.WorkflowUpdateRequest;
import com.taskflow.workflow_service.service.JobExecutionService;
import com.taskflow.workflow_service.service.WorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/workflows")
@RequiredArgsConstructor
@Slf4j
public class WorkflowController {

    private final WorkflowService workflowService;
    private final JobExecutionService jobExecutionService;

    @PostMapping
    public ResponseEntity<WorkflowResponse> createWorkflow(@Valid @RequestBody WorkflowCreateRequest request) {
        log.info("Creating workflow: {}", request.getName());
        WorkflowResponse response = workflowService.createWorkflow(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkflowResponse> getWorkflow(@PathVariable UUID id) {
        log.info("Getting workflow: {}", id);
        WorkflowResponse response = workflowService.getWorkflow(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<WorkflowResponse>> listWorkflows(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("Listing workflows (page={}, size={})", page, size);
        Pageable pageable = PageRequest.of(page, size);
        Page<WorkflowResponse> response = workflowService.listWorkflows(pageable);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<WorkflowResponse> updateWorkflow(
            @PathVariable UUID id,
            @Valid @RequestBody WorkflowUpdateRequest request) {
        log.info("Updating workflow: {}", id);
        WorkflowResponse response = workflowService.updateWorkflow(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkflow(@PathVariable UUID id) {
        log.info("Deleting workflow: {}", id);
        workflowService.deleteWorkflow(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{workflowId}/jobs")
    public ResponseEntity<List<JobResponse>> getWorkflowJobs(@PathVariable UUID workflowId) {
        log.info("Getting all jobs for workflow: {}", workflowId);
        List<JobResponse> jobs = jobExecutionService.getJobsByWorkflow(workflowId);
        return ResponseEntity.ok(jobs);
    }
}
