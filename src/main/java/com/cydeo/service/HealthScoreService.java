package com.cydeo.service;

import com.cydeo.client.ProjectClient;
import com.cydeo.client.TaskClient;
import com.cydeo.dto.feign.FeignResponseWrapper;
import com.cydeo.dto.feign.ProjectDTO;
import com.cydeo.dto.feign.TaskDTO;
import com.cydeo.dto.response.HealthScoreDTO;
import com.cydeo.dto.response.VelocityDTO;
import com.cydeo.exception.AiServiceException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class HealthScoreService {

    private static final Logger log = LoggerFactory.getLogger(HealthScoreService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ProjectClient projectClient;
    private final TaskClient taskClient;
    private final ObjectMapper objectMapper;

    public HealthScoreService(ProjectClient projectClient, TaskClient taskClient) {
        this.projectClient = projectClient;
        this.taskClient = taskClient;
        this.objectMapper = new ObjectMapper();
    }

    public HealthScoreDTO calculateHealthScore(String projectCode) {

        ProjectDTO project = fetchProject(projectCode);
        if (project == null) {
            throw new AiServiceException("Project not found: " + projectCode);
        }

        List<TaskDTO> tasks = fetchTasksByProject(projectCode);
        LocalDate today = LocalDate.now();

        // Calculate completion ratio
        long totalTasks = tasks.size();
        long completedTasks = tasks.stream()
                .filter(t -> "COMPLETED".equalsIgnoreCase(t.getTaskStatus()))
                .count();
        long inProgressTasks = tasks.stream()
                .filter(t -> "IN_PROGRESS".equalsIgnoreCase(t.getTaskStatus()))
                .count();
        long openTasks = tasks.stream()
                .filter(t -> "OPEN".equalsIgnoreCase(t.getTaskStatus()))
                .count();

        double completionRatio = totalTasks > 0 ? (double) completedTasks / totalTasks : 0;

        // Calculate time progress
        double timeRatio = 1.0;
        if (project.getStartDate() != null && project.getEndDate() != null) {
            try {
                LocalDate start = LocalDate.parse(project.getStartDate(), DATE_FMT);
                LocalDate end = LocalDate.parse(project.getEndDate(), DATE_FMT);
                long totalDays = ChronoUnit.DAYS.between(start, end);
                long elapsedDays = ChronoUnit.DAYS.between(start, today);
                if (totalDays > 0) {
                    timeRatio = Math.min(1.0, (double) elapsedDays / totalDays);
                }
            } catch (Exception e) {
                log.warn("Failed to parse dates for project {}", projectCode);
            }
        }

        // Find stale tasks (IN_PROGRESS for > 7 days)
        long staleTasks = tasks.stream()
                .filter(t -> "IN_PROGRESS".equalsIgnoreCase(t.getTaskStatus()))
                .filter(t -> isStale(t, today, 7))
                .count();

        // Calculate score (0–100)
        int score = 100;

        // Deduct for low completion vs time elapsed
        if (timeRatio > 0 && completionRatio < timeRatio) {
            double gap = timeRatio - completionRatio;
            score -= (int) (gap * 40); // max -40 points
        }

        // Deduct for stale tasks
        score -= (int) (staleTasks * 8); // -8 per stale task

        // Deduct if too many OPEN tasks remain
        if (totalTasks > 0) {
            double openRatio = (double) openTasks / totalTasks;
            if (openRatio > 0.5) {
                score -= 10;
            }
        }

        // Bonus for high completion
        if (completionRatio >= 0.8) {
            score += 10;
        }

        score = Math.max(0, Math.min(100, score));

        // Build improvements
        List<String> improvements = new ArrayList<>();
        if (staleTasks > 0) {
            improvements.add(staleTasks + " task(s) have been IN_PROGRESS for more than 7 days — possible bottleneck.");
        }
        if (timeRatio > 0.7 && completionRatio < 0.5) {
            improvements.add("More than 70% of time elapsed but less than 50% of tasks completed.");
        }
        if (openTasks > inProgressTasks + completedTasks && totalTasks > 0) {
            improvements.add("Most tasks are still OPEN — consider starting more tasks.");
        }

        // Grade
        String grade;
        if (score >= 90) grade = "A";
        else if (score >= 80) grade = "B";
        else if (score >= 65) grade = "C";
        else if (score >= 50) grade = "D";
        else grade = "F";

        // Summary
        String summary = String.format("Project has %d total tasks: %d completed, %d in progress, %d open. Score: %d/100.",
                totalTasks, completedTasks, inProgressTasks, openTasks, score);

        // Velocity (simplified: count completed tasks)
        VelocityDTO velocity = VelocityDTO.builder()
                .last7Days((int) completedTasks) // simplified — would need task completion dates
                .last30Days((int) completedTasks)
                .trend(completedTasks >= totalTasks / 2 ? "GOOD" : "SLOW")
                .build();

        return HealthScoreDTO.builder()
                .projectCode(projectCode)
                .score(score)
                .grade(grade)
                .summary(summary)
                .improvements(improvements)
                .velocity(velocity)
                .build();
    }

    private boolean isStale(TaskDTO task, LocalDate today, int thresholdDays) {
        if (task.getAssignedDate() == null) return false;
        try {
            LocalDate assigned = LocalDate.parse(task.getAssignedDate(), DATE_FMT);
            return ChronoUnit.DAYS.between(assigned, today) > thresholdDays;
        } catch (Exception e) {
            return false;
        }
    }

    private ProjectDTO fetchProject(String projectCode) {
        try {
            ResponseEntity<FeignResponseWrapper> resp = projectClient.getProject(projectCode);
            if (resp.getBody() != null && resp.getBody().isSuccess()) {
                return objectMapper.convertValue(resp.getBody().getData(), ProjectDTO.class);
            }
        } catch (Exception e) {
            log.error("Failed to fetch project {}", projectCode, e);
        }
        return null;
    }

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

}
