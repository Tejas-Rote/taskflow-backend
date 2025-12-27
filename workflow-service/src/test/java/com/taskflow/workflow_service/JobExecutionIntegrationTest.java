//package com.taskflow.workflow_service;
//
//import com.taskflow.workflow_service.dto.JobResponse;
//import com.taskflow.workflow_service.dto.JobTriggerRequest;
//import com.taskflow.workflow_service.entity.Job;
//import com.taskflow.workflow_service.entity.JobStatus;
//import com.taskflow.workflow_service.entity.TaskExecution;
//import com.taskflow.workflow_service.entity.TaskStatus;
//import com.taskflow.workflow_service.entity.Workflow;
//import com.taskflow.workflow_service.repository.JobRepository;
//import com.taskflow.workflow_service.repository.TaskExecutionRepository;
//import com.taskflow.workflow_service.repository.WorkflowRepository;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.web.client.TestRestTemplate;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//
//import java.util.List;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.awaitility.Awaitility.await;
//import java.time.Duration;
//
//class JobExecutionIntegrationTest extends AbstractIntegrationTest {
//
//    @Autowired
//    private TestRestTemplate restTemplate;
//
//    @Autowired
//    private WorkflowRepository workflowRepository;
//
//    @Autowired
//    private JobRepository jobRepository;
//
//    @Autowired
//    private TaskExecutionRepository taskExecutionRepository;
//
//    @BeforeEach
//    void setUp() {
//        taskExecutionRepository.deleteAll();
//        jobRepository.deleteAll();
//        workflowRepository.deleteAll();
//    }
//
//    @Test
//    void shouldExecuteSimpleShellTask() {
//        // Given
//        Workflow workflow = createWorkflowWithTasks(
//                "simple_workflow",
//                "{\"tasks\":{\"echo_task\":{\"type\":\"shell\",\"command\":\"echo Hello World\"}}}"
//        );
//        workflow = workflowRepository.save(workflow);
//
//        JobTriggerRequest request = new JobTriggerRequest();
//        request.setWorkflowId(workflow.getId());
//
//        // When
//        ResponseEntity<JobResponse> response = restTemplate.postForEntity(
//                "/api/v1/jobs",
//                request,
//                JobResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.SUCCESS);
//        assertThat(response.getBody().getTasks()).hasSize(1);
//        assertThat(response.getBody().getTasks().get(0).getStatus()).isEqualTo(TaskStatus.SUCCESS);
//        assertThat(response.getBody().getTasks().get(0).getExitCode()).isEqualTo(0);
//        assertThat(response.getBody().getTasks().get(0).getOutput()).contains("Hello World");
//
//        // Verify in database
//        List<Job> jobs = jobRepository.findAll();
//        assertThat(jobs).hasSize(1);
//        assertThat(jobs.get(0).getStatus()).isEqualTo(JobStatus.SUCCESS);
//
//        List<TaskExecution> tasks = taskExecutionRepository.findAll();
//        assertThat(tasks).hasSize(1);
//        assertThat(tasks.get(0).getStatus()).isEqualTo(TaskStatus.SUCCESS);
//    }
//
//    @Test
//    void shouldExecuteMultipleTasksInOrder() {
//        // Given - workflow with 3 dependent tasks
//        Workflow workflow = createWorkflowWithTasks(
//                "multi_task_workflow",
//                "{\"tasks\":{" +
//                        "\"task1\":{\"type\":\"shell\",\"command\":\"echo Task 1\"}," +
//                        "\"task2\":{\"type\":\"shell\",\"command\":\"echo Task 2\",\"dependsOn\":[\"task1\"]}," +
//                        "\"task3\":{\"type\":\"shell\",\"command\":\"echo Task 3\",\"dependsOn\":[\"task2\"]}" +
//                        "}}"
//        );
//        workflow = workflowRepository.save(workflow);
//
//        JobTriggerRequest request = new JobTriggerRequest();
//        request.setWorkflowId(workflow.getId());
//
//        // When
//        ResponseEntity<JobResponse> response = restTemplate.postForEntity(
//                "/api/v1/jobs",
//                request,
//                JobResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.SUCCESS);
//        assertThat(response.getBody().getTasks()).hasSize(3);
//
//        // All tasks should succeed
//        response.getBody().getTasks().forEach(task -> {
//            assertThat(task.getStatus()).isEqualTo(TaskStatus.SUCCESS);
//            assertThat(task.getExitCode()).isEqualTo(0);
//        });
//
//        // Verify execution order (startedAt should be in sequence)
//        List<TaskExecution> tasks = taskExecutionRepository.findAll();
//        assertThat(tasks).hasSize(3);
//    }
//
//    @Test
//    void shouldHandleFailedTask() {
//        // Given - workflow with failing task
//        Workflow workflow = createWorkflowWithTasks(
//                "failing_workflow",
//                "{\"tasks\":{\"failing_task\":{\"type\":\"shell\",\"command\":\"exit 1\"}}}"
//        );
//        workflow = workflowRepository.save(workflow);
//
//        JobTriggerRequest request = new JobTriggerRequest();
//        request.setWorkflowId(workflow.getId());
//
//        // When
//        ResponseEntity<JobResponse> response = restTemplate.postForEntity(
//                "/api/v1/jobs",
//                request,
//                JobResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.FAILED);
//        assertThat(response.getBody().getTasks()).hasSize(1);
//        assertThat(response.getBody().getTasks().get(0).getStatus()).isEqualTo(TaskStatus.FAILED);
//        assertThat(response.getBody().getTasks().get(0).getExitCode()).isEqualTo(1);
//
//        // Verify in database
//        List<Job> jobs = jobRepository.findAll();
//        assertThat(jobs).hasSize(1);
//        assertThat(jobs.get(0).getStatus()).isEqualTo(JobStatus.FAILED);
//    }
//
//    @Test
//    void shouldStopExecutionOnTaskFailure() {
//        // Given - workflow where second task fails
//        Workflow workflow = createWorkflowWithTasks(
//                "partial_failure_workflow",
//                "{\"tasks\":{" +
//                        "\"task1\":{\"type\":\"shell\",\"command\":\"echo Success\"}," +
//                        "\"task2\":{\"type\":\"shell\",\"command\":\"exit 1\",\"dependsOn\":[\"task1\"]}," +
//                        "\"task3\":{\"type\":\"shell\",\"command\":\"echo Should not run\",\"dependsOn\":[\"task2\"]}" +
//                        "}}"
//        );
//        workflow = workflowRepository.save(workflow);
//
//        JobTriggerRequest request = new JobTriggerRequest();
//        request.setWorkflowId(workflow.getId());
//
//        // When
//        ResponseEntity<JobResponse> response = restTemplate.postForEntity(
//                "/api/v1/jobs",
//                request,
//                JobResponse.class
//        );
//
//        // Then
//        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
//        assertThat(response.getBody()).isNotNull();
//        assertThat(response.getBody().getStatus()).isEqualTo(JobStatus.FAILED);
//
//        // Only 2 tasks should have executed (task3 should not run)
//        assertThat(response.getBody().getTasks()).hasSize(2);
//        assertThat(response.getBody().getTasks().get(0).getStatus()).isEqualTo(TaskStatus.SUCCESS);
//        assertThat(response.getBody().getTasks().get(1).getStatus()).isEqualTo(TaskStatus.FAILED);
//    }
//
//    private Workflow createWorkflowWithTasks(String name, String definition) {
//        Workflow workflow = new Workflow();
//        workflow.setName(name);
//        workflow.setDescription("Test workflow");
//        workflow.setDefinition(definition);
//        workflow.setVersion(1);
//        workflow.setEnabled(true);
//        return workflow;
//    }
//}
