package com.cydeo.service;

import com.cydeo.client.TaskClient;
import com.cydeo.client.UserClient;
import com.cydeo.dto.feign.FeignResponseWrapper;
import com.cydeo.dto.feign.TaskDTO;
import com.cydeo.dto.feign.UserDTO;
import com.cydeo.dto.request.AssignmentRequest;
import com.cydeo.dto.response.AssignmentSuggestionDTO;
import com.cydeo.dto.response.EmployeeRecommendation;
import com.cydeo.exception.AiServiceException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SmartAssignmentService {

    private static final Logger log = LoggerFactory.getLogger(SmartAssignmentService.class);

    private final UserClient userClient;
    private final TaskClient taskClient;
    private final ObjectMapper objectMapper;

    public SmartAssignmentService(UserClient userClient, TaskClient taskClient) {
        this.userClient = userClient;
        this.taskClient = taskClient;
        this.objectMapper = new ObjectMapper();
    }

    public AssignmentSuggestionDTO suggestAssignee(AssignmentRequest request) {

        // 1. Get all employees
        List<UserDTO> employees = fetchEmployees();
        if (employees.isEmpty()) {
            throw new AiServiceException("No employees found.");
        }

        // 2. Get all tasks for this project (to check familiarity)
        List<TaskDTO> projectTasks = fetchTasksByProject(request.getProjectCode());

        // 3. Score each employee
        List<EmployeeRecommendation> recommendations = new ArrayList<>();

        for (UserDTO employee : employees) {
            String username = employee.getUserName();
            double score = 0.0;
            List<String> reasons = new ArrayList<>();

            // Factor 1: Active task count (lower is better)
            int activeTaskCount = fetchNonCompletedCount(username);
            double workloadScore = Math.max(0, 1.0 - (activeTaskCount / 10.0));
            score += workloadScore * 0.5; // 50% weight
            reasons.add(activeTaskCount + " active task(s)");

            // Factor 2: Project familiarity (has worked on this project before?)
            long taskCountOnProject = projectTasks.stream()
                    .filter(t -> username.equalsIgnoreCase(t.getAssignedEmployee()))
                    .count();
            long completedOnProject = projectTasks.stream()
                    .filter(t -> username.equalsIgnoreCase(t.getAssignedEmployee())
                            && "COMPLETED".equalsIgnoreCase(t.getTaskStatus()))
                    .count();
            if (taskCountOnProject > 0) {
                score += 0.3; // 30% bonus for project familiarity
                reasons.add(completedOnProject + " task(s) completed on this project");
            } else {
                reasons.add("No prior experience on this project");
            }

            // Factor 3: Balance bonus (prefer employees with fewer OPEN tasks)
            long openTasks = projectTasks.stream()
                    .filter(t -> username.equalsIgnoreCase(t.getAssignedEmployee())
                            && "OPEN".equalsIgnoreCase(t.getTaskStatus()))
                    .count();
            if (openTasks == 0) {
                score += 0.2; // 20% bonus if no open tasks on this project
                reasons.add("No pending OPEN tasks on this project");
            }

            score = Math.min(1.0, score);

            recommendations.add(EmployeeRecommendation.builder()
                    .username(username)
                    .fullName(employee.getFirstName() + " " + employee.getLastName())
                    .score(Math.round(score * 100.0) / 100.0)
                    .reason(String.join(", ", reasons))
                    .build());
        }

        // Sort by score descending
        recommendations.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));

        // Return top 5
        List<EmployeeRecommendation> top5 = recommendations.stream()
                .limit(5)
                .collect(Collectors.toList());

        return AssignmentSuggestionDTO.builder()
                .projectCode(request.getProjectCode())
                .recommendations(top5)
                .build();
    }

    @SuppressWarnings("unchecked")
    private List<UserDTO> fetchEmployees() {
        try {
            ResponseEntity<FeignResponseWrapper> resp = userClient.getEmployees();
            if (resp.getBody() != null && resp.getBody().isSuccess()) {
                return objectMapper.convertValue(resp.getBody().getData(),
                        new TypeReference<List<UserDTO>>() {});
            }
        } catch (Exception e) {
            log.error("Failed to fetch employees", e);
        }
        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private List<TaskDTO> fetchTasksByProject(String projectCode) {
        try {
            ResponseEntity<FeignResponseWrapper> resp = taskClient.getTasksByProject(projectCode);
            if (resp.getBody() != null && resp.getBody().isSuccess()) {
                return objectMapper.convertValue(resp.getBody().getData(),
                        new TypeReference<List<TaskDTO>>() {});
            }
        } catch (Exception e) {
            log.error("Failed to fetch tasks for project {}", projectCode, e);
        }
        return Collections.emptyList();
    }

    private int fetchNonCompletedCount(String username) {
        try {
            ResponseEntity<FeignResponseWrapper> resp = taskClient.getNonCompletedCountByEmployee(username);
            if (resp.getBody() != null && resp.getBody().isSuccess()) {
                return objectMapper.convertValue(resp.getBody().getData(), Integer.class);
            }
        } catch (Exception e) {
            log.warn("Failed to fetch task count for {}", username);
        }
        return 0;
    }

}
