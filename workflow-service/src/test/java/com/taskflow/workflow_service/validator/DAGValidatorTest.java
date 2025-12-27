//package com.taskflow.workflow_service.validator;
//
//import com.taskflow.workflow_service.model.TaskDefinition;
//import com.taskflow.workflow_service.model.WorkflowDefinition;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.assertj.core.api.Assertions.assertThatThrownBy;
//
//class DAGValidatorTest {
//
//    private DAGValidator validator;
//
//    @BeforeEach
//    void setUp() {
//        validator = new DAGValidator();
//    }
//
//    @Test
//    void shouldValidateSimpleWorkflow() {
//        // Given
//        WorkflowDefinition definition = new WorkflowDefinition();
//        Map<String, TaskDefinition> tasks = new HashMap<>();
//
//        TaskDefinition task = new TaskDefinition();
//        task.setType("shell");
//        task.setCommand("echo hello");
//        tasks.put("task1", task);
//
//        definition.setTasks(tasks);
//
//        // When/Then - should not throw
//        validator.validate(definition);
//    }
//
//    @Test
//    void shouldDetectCycle() {
//        // Given - cyclic dependency
//        WorkflowDefinition definition = new WorkflowDefinition();
//        Map<String, TaskDefinition> tasks = new HashMap<>();
//
//        TaskDefinition taskA = new TaskDefinition();
//        taskA.setType("shell");
//        taskA.setCommand("echo a");
//        taskA.setDependsOn(List.of("taskB"));
//
//        TaskDefinition taskB = new TaskDefinition();
//        taskB.setType("shell");
//        taskB.setCommand("echo b");
//        taskB.setDependsOn(List.of("taskA"));
//
//        tasks.put("taskA", taskA);
//        tasks.put("taskB", taskB);
//        definition.setTasks(tasks);
//
//        // When/Then
//        assertThatThrownBy(() -> validator.validate(definition))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("cycle");
//    }
//
//    @Test
//    void shouldDetectMissingDependency() {
//        // Given
//        WorkflowDefinition definition = new WorkflowDefinition();
//        Map<String, TaskDefinition> tasks = new HashMap<>();
//
//        TaskDefinition task = new TaskDefinition();
//        task.setType("shell");
//        task.setCommand("echo hello");
//        task.setDependsOn(List.of("nonexistent"));
//        tasks.put("task1", task);
//
//        definition.setTasks(tasks);
//
//        // When/Then
//        assertThatThrownBy(() -> validator.validate(definition))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("non-existent");
//    }
//
//    @Test
//    void shouldComputeTopologicalSort() {
//        // Given
//        WorkflowDefinition definition = new WorkflowDefinition();
//        Map<String, TaskDefinition> tasks = new HashMap<>();
//
//        TaskDefinition extract = new TaskDefinition();
//        extract.setType("shell");
//        extract.setCommand("echo extract");
//
//        TaskDefinition transform = new TaskDefinition();
//        transform.setType("shell");
//        transform.setCommand("echo transform");
//        transform.setDependsOn(List.of("extract"));
//
//        TaskDefinition load = new TaskDefinition();
//        load.setType("shell");
//        load.setCommand("echo load");
//        load.setDependsOn(List.of("transform"));
//
//        tasks.put("extract", extract);
//        tasks.put("transform", transform);
//        tasks.put("load", load);
//        definition.setTasks(tasks);
//
//        // When
//        List<String> order = validator.topologicalSort(definition);
//
//        // Then
//        assertThat(order).containsExactly("extract", "transform", "load");
//    }
//
//    @Test
//    void shouldRejectUnsupportedTaskType() {
//        // Given
//        WorkflowDefinition definition = new WorkflowDefinition();
//        Map<String, TaskDefinition> tasks = new HashMap<>();
//
//        TaskDefinition task = new TaskDefinition();
//        task.setType("http"); // Not supported in Phase 1
//        task.setCommand("some command");
//        tasks.put("task1", task);
//
//        definition.setTasks(tasks);
//
//        // When/Then
//        assertThatThrownBy(() -> validator.validate(definition))
//                .isInstanceOf(IllegalArgumentException.class)
//                .hasMessageContaining("unsupported type");
//    }
//}
