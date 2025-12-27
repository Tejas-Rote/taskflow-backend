//package com.taskflow.workflow_service;
//
//import com.taskflow.workflow_service.dto.WorkflowCreateRequest;
//import com.taskflow.workflow_service.dto.WorkflowResponse;
//import com.taskflow.workflow_service.dto.WorkflowUpdateRequest;
//import com.taskflow.workflow_service.entity.Workflow;
//import com.taskflow.workflow_service.repository.WorkflowRepository;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.web.client.TestRestTemplate;
//import org.springframework.core.ParameterizedTypeReference;
//import org.springframework.http.HttpEntity;
//import org.springframework.http.HttpMethod;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//
//import java.util.HashMap;
//import java.util.Map;
//import java.util.UUID;
//
//import static org.assertj.core.api.Assertions.assertThat;
//
//class WorkflowCrudIntegrationTest extends AbstractIntegrationTest {
//
//    @Autowired
//    private TestRestTemplate restTemplate;
//
//    @Autowired
//    private WorkflowRepository workflowRepository;
//
//    @BeforeEach
//    void setUp() {
//        workflowRepository.deleteAll();
//    }
//
//    @Test
//    void shouldCreateWorkflow() {
//        // Given
//        WorkflowCreateRequest request = new WorkflowCreateRequest();
//        request.setName("test_workflow");
//        request.setDescription("Test workflow");
//
//        Map<String, Object> definition = new HashMap<>();
//        Map<String, Object> tasks = new HashMap<>();
//        Map<String, Object> task1 = new HashMap<>();
//        task1.put("type", "shell");
//        task1.put("command", "echo hello");
//        tasks.put("task1", task1);
//        definition.put("tasks", tasks);
//        request.setDefinition(definition);
//
//        // When
//        ResponseEntity<WorkflowResponse> response = restTemplate.postForEntity(
//                "/api/v1/workflows",
//                request,
//                WorkflowResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getId()).isNotNull();
//        assertThat(response.getBody().getName()).isEqualTo("test_workflow");
//        assertThat(response.getBody().getVersion()).isEqualTo(1);
//        assertThat(response.getBody().getEnabled()).isTrue();
//
//        // Verify in database
//        assertThat(workflowRepository.count()).isEqualTo(1);
//    }
//
//    @Test
//    void shouldGetWorkflowById() {
//        // Given
//        Workflow workflow = createTestWorkflow("get_test");
//        workflow = workflowRepository.save(workflow);
//
//        // When
//        ResponseEntity<WorkflowResponse> response = restTemplate.getForEntity(
//                "/api/v1/workflows/" + workflow.getId(),
//                WorkflowResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getId()).isEqualTo(workflow.getId());
//        assertThat(response.getBody().getName()).isEqualTo("get_test");
//    }
//
//    @Test
//    void shouldListWorkflows() {
//        // Given
//        workflowRepository.save(createTestWorkflow("workflow1"));
//        workflowRepository.save(createTestWorkflow("workflow2"));
//        workflowRepository.save(createTestWorkflow("workflow3"));
//
//        // When
//        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
//                "/api/v1/workflows?page=0&size=10",
//                HttpMethod.GET,
//                null,
//                new ParameterizedTypeReference<Map<String, Object>>() {}
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().get("totalElements")).isEqualTo(3);
//    }
//
//    @Test
//    void shouldUpdateWorkflow() {
//        // Given
//        Workflow workflow = createTestWorkflow("update_test");
//        workflow = workflowRepository.save(workflow);
//
//        WorkflowUpdateRequest updateRequest = new WorkflowUpdateRequest();
//        updateRequest.setDescription("Updated description");
//        updateRequest.setEnabled(false);
//
//        // When
//        ResponseEntity<WorkflowResponse> response = restTemplate.exchange(
//                "/api/v1/workflows/" + workflow.getId(),
//                HttpMethod.PUT,
//                new HttpEntity<>(updateRequest),
//                WorkflowResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getDescription()).isEqualTo("Updated description");
//        assertThat(response.getBody().getEnabled()).isFalse();
//    }
//
//    @Test
//    void shouldDeleteWorkflow() {
//        // Given
//        Workflow workflow = createTestWorkflow("delete_test");
//        workflow = workflowRepository.save(workflow);
//        UUID workflowId = workflow.getId();
//
//        // When
//        ResponseEntity<Void> response = restTemplate.exchange(
//                "/api/v1/workflows/" + workflowId,
//                HttpMethod.DELETE,
//                null,
//                Void.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
//        assertThat(workflowRepository.findById(workflowId)).isEmpty();
//    }
//
//    @Test
//    void shouldRejectWorkflowWithCycle() {
//        // Given - workflow with cyclic dependency
//        WorkflowCreateRequest request = new WorkflowCreateRequest();
//        request.setName("cyclic_workflow");
//        request.setDescription("Has cycle");
//
//        Map<String, Object> definition = new HashMap<>();
//        Map<String, Object> tasks = new HashMap<>();
//
//        Map<String, Object> taskA = new HashMap<>();
//        taskA.put("type", "shell");
//        taskA.put("command", "echo a");
//        taskA.put("dependsOn", new String[]{"taskB"});
//
//        Map<String, Object> taskB = new HashMap<>();
//        taskB.put("type", "shell");
//        taskB.put("command", "echo b");
//        taskB.put("dependsOn", new String[]{"taskA"});
//
//        tasks.put("taskA", taskA);
//        tasks.put("taskB", taskB);
//        definition.put("tasks", tasks);
//        request.setDefinition(definition);
//
//        // When
//        ResponseEntity<String> response = restTemplate.postForEntity(
//                "/api/v1/workflows",
//                request,
//                String.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
//        assertThat(response.getBody()).contains("cycle");
//    }
//
//    private Workflow createTestWorkflow(String name) {
//        Workflow workflow = new Workflow();
//        workflow.setName(name);
//        workflow.setDescription("Test workflow");
//        workflow.setDefinition("{\"tasks\":{\"task1\":{\"type\":\"shell\",\"command\":\"echo test\"}}}");
//        workflow.setVersion(1);
//        workflow.setEnabled(true);
//        return workflow;
//    }
//}
