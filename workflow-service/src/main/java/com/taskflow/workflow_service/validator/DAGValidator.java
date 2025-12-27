package com.taskflow.workflow_service.validator;

import com.taskflow.workflow_service.model.TaskDefinition;
import com.taskflow.workflow_service.model.WorkflowDefinition;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class DAGValidator {

    /**
     * Validates the workflow definition DAG
     * @param definition The workflow definition to validate
     * @throws IllegalArgumentException if validation fails
     */
    public void validate(WorkflowDefinition definition) {
        if (definition == null || definition.getTasks() == null || definition.getTasks().isEmpty()) {
            throw new IllegalArgumentException("Workflow must contain at least one task");
        }

        Map<String, TaskDefinition> tasks = definition.getTasks();

        // Validate each task
        for (Map.Entry<String, TaskDefinition> entry : tasks.entrySet()) {
            String taskId = entry.getKey();
            TaskDefinition task = entry.getValue();

            // Check task type
            if (!"shell".equalsIgnoreCase(task.getType()) && !"sql".equalsIgnoreCase(task.getType())) {
                throw new IllegalArgumentException(
                        "Task '" + taskId + "' has unsupported type '" + task.getType() +
                                "'. Supported types: shell, sql"
                );
            }

            // UPDATED: Validate based on task type
            if ("shell".equalsIgnoreCase(task.getType())) {
                // Shell tasks require 'command'
                if (task.getCommand() == null || task.getCommand().trim().isEmpty()) {
                    throw new IllegalArgumentException("Task '" + taskId + "' must have a command");
                }
            } else if ("sql".equalsIgnoreCase(task.getType())) {
                // SQL tasks require 'query'
                if (task.getQuery() == null || task.getQuery().trim().isEmpty()) {
                    throw new IllegalArgumentException("Task '" + taskId + "' must have a query");
                }
            }

            // Validate dependencies exist
            if (task.getDependsOn() != null) {
                for (String dependency : task.getDependsOn()) {
                    if (!tasks.containsKey(dependency)) {
                        throw new IllegalArgumentException(
                                "Task '" + taskId + "' depends on non-existent task '" + dependency + "'");
                    }
                }
            }
        }

        // Check for cycles
        detectCycles(tasks);
    }


    /**
     * Computes topological sort order for task execution using Kahn's algorithm
     * @param definition The workflow definition
     * @return List of task IDs in execution order
     */
    public List<String> topologicalSort(WorkflowDefinition definition) {
        Map<String, TaskDefinition> tasks = definition.getTasks();

        // Calculate in-degree for each task
        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, List<String>> adjacencyList = new HashMap<>();

        // Initialize
        for (String taskId : tasks.keySet()) {
            inDegree.put(taskId, 0);
            adjacencyList.put(taskId, new ArrayList<>());
        }

        // Build graph
        for (Map.Entry<String, TaskDefinition> entry : tasks.entrySet()) {
            String taskId = entry.getKey();
            TaskDefinition task = entry.getValue();

            if (task.getDependsOn() != null) {
                for (String dependency : task.getDependsOn()) {
                    adjacencyList.get(dependency).add(taskId);
                    inDegree.put(taskId, inDegree.get(taskId) + 1);
                }
            }
        }

        // Find all tasks with in-degree 0 (root tasks)
        Queue<String> queue = new LinkedList<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        // Perform topological sort
        List<String> sortedOrder = new ArrayList<>();
        while (!queue.isEmpty()) {
            String current = queue.poll();
            sortedOrder.add(current);

            // Reduce in-degree for neighbors
            for (String neighbor : adjacencyList.get(current)) {
                inDegree.put(neighbor, inDegree.get(neighbor) - 1);
                if (inDegree.get(neighbor) == 0) {
                    queue.offer(neighbor);
                }
            }
        }

        // If sorted order doesn't contain all tasks, there's a cycle
        if (sortedOrder.size() != tasks.size()) {
            throw new IllegalArgumentException("Workflow contains a cycle - topological sort failed");
        }

        return sortedOrder;
    }

    /**
     * Detects cycles in the DAG using DFS
     */
    private void detectCycles(Map<String, TaskDefinition> tasks) {
        Set<String> visited = new HashSet<>();
        Set<String> recursionStack = new HashSet<>();

        for (String taskId : tasks.keySet()) {
            if (hasCycleDFS(taskId, tasks, visited, recursionStack)) {
                throw new IllegalArgumentException("Workflow contains a cycle involving task: " + taskId);
            }
        }
    }

    private boolean hasCycleDFS(String taskId, Map<String, TaskDefinition> tasks,
                                Set<String> visited, Set<String> recursionStack) {
        if (recursionStack.contains(taskId)) {
            return true; // Cycle detected
        }

        if (visited.contains(taskId)) {
            return false; // Already processed
        }

        visited.add(taskId);
        recursionStack.add(taskId);

        TaskDefinition task = tasks.get(taskId);
        if (task.getDependsOn() != null) {
            for (String dependency : task.getDependsOn()) {
                if (hasCycleDFS(dependency, tasks, visited, recursionStack)) {
                    return true;
                }
            }
        }

        recursionStack.remove(taskId);
        return false;
    }
}
