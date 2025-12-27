package com.taskflow.workflow_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.workflow_service.dto.WorkflowCreateRequest;
import com.taskflow.workflow_service.dto.WorkflowResponse;
import com.taskflow.workflow_service.dto.WorkflowUpdateRequest;
import com.taskflow.workflow_service.entity.Workflow;
import com.taskflow.workflow_service.model.WorkflowDefinition;
import com.taskflow.workflow_service.repository.WorkflowRepository;
import com.taskflow.workflow_service.validator.DAGValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final ObjectMapper objectMapper;
    private final DAGValidator dagValidator;

    @Transactional
    public WorkflowResponse createWorkflow(WorkflowCreateRequest request) {
        // Check if workflow with same name already exists
        if (workflowRepository.existsByNameAndVersion(request.getName(), 1)) {
            throw new IllegalArgumentException("Workflow with name '" + request.getName() + "' already exists");
        }

        // Parse and validate DAG
        WorkflowDefinition definition = parseDefinition(request.getDefinition());
        dagValidator.validate(definition);

        Workflow workflow = new Workflow();
        workflow.setName(request.getName());
        workflow.setDescription(request.getDescription());
        workflow.setDefinition(convertToJson(request.getDefinition()));
        workflow.setVersion(1);
        workflow.setEnabled(true);

        Workflow saved = workflowRepository.save(workflow);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public WorkflowResponse getWorkflow(UUID id) {
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found with id: " + id));
        return mapToResponse(workflow);
    }

    @Transactional(readOnly = true)
    public Page<WorkflowResponse> listWorkflows(Pageable pageable) {
        return workflowRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    @Transactional
    public WorkflowResponse updateWorkflow(UUID id, WorkflowUpdateRequest request) {
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found with id: " + id));

        if (request.getDescription() != null) {
            workflow.setDescription(request.getDescription());
        }
        if (request.getDefinition() != null) {
            // Validate new definition
            WorkflowDefinition definition = parseDefinition(request.getDefinition());
            dagValidator.validate(definition);
            workflow.setDefinition(convertToJson(request.getDefinition()));
        }
        if (request.getEnabled() != null) {
            workflow.setEnabled(request.getEnabled());
        }

        Workflow updated = workflowRepository.save(workflow);
        return mapToResponse(updated);
    }

    @Transactional
    public void deleteWorkflow(UUID id) {
        if (!workflowRepository.existsById(id)) {
            throw new IllegalArgumentException("Workflow not found with id: " + id);
        }
        workflowRepository.deleteById(id);
    }

    private WorkflowResponse mapToResponse(Workflow workflow) {
        WorkflowResponse response = new WorkflowResponse();
        response.setId(workflow.getId());
        response.setName(workflow.getName());
        response.setDescription(workflow.getDescription());
        response.setDefinition(convertToMap(workflow.getDefinition()));
        response.setVersion(workflow.getVersion());
        response.setEnabled(workflow.getEnabled());
        response.setCreatedBy(workflow.getCreatedBy());
        response.setCreatedAt(workflow.getCreatedAt());
        response.setUpdatedAt(workflow.getUpdatedAt());
        return response;
    }

    private WorkflowDefinition parseDefinition(Object obj) {
        return objectMapper.convertValue(obj, WorkflowDefinition.class);
    }

    private String convertToJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert to JSON", e);
        }
    }

    private java.util.Map<String, Object> convertToMap(String json) {
        try {
            return objectMapper.readValue(json, java.util.Map.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse JSON", e);
        }
    }
}
