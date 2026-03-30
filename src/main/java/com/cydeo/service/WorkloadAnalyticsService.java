package com.cydeo.service;

import com.cydeo.client.ProjectClient;
import com.cydeo.client.TaskClient;
import com.cydeo.client.UserClient;
import com.cydeo.dto.feign.FeignResponseWrapper;
import com.cydeo.dto.feign.ProjectDTO;
import com.cydeo.dto.feign.TaskDTO;
import com.cydeo.dto.feign.UserDTO;
import com.cydeo.dto.response.*;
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
import java.util.stream.Collectors;

@Service
public class WorkloadAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(WorkloadAnalyticsService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ProjectClient projectClient;
    private final TaskClient taskClient;
    private final UserClient userClient;
    private final ObjectMapper objectMapper;

    public WorkloadAnalyticsService(ProjectClient projectClient, TaskClient taskClient, UserClient userClient) {
        this.projectClient = projectClient;
        this.taskClient = taskClient;
        this.userClient = userClient;
        this.objectMapper = new ObjectMapper();
    }

    public WorkloadAnalyticsDTO analyze(String projectCode) {
        ProjectDTO project = fetchProject(projectCode);
        if (project == null) {
            throw new AiServiceException("Project not found: " + projectCode);
        }

        List<TaskDTO> tasks = fetchTasksByProject(projectCode);
        LocalDate today = LocalDate.now();

        // ── Project Health ─────────────────────────────────────
        long total = tasks.size();
        long completed = tasks.stream().filter(t -> "COMPLETED".equalsIgnoreCase(t.getTaskStatus())).count();
        int pct = total > 0 ? (int) ((completed * 100) / total) : 0;

        String eta = "N/A";
        String risk = "LOW";
        List<String> riskFactors = new ArrayList<>();

        if (project.getEndDate() != null) {
            try {
                LocalDate end = LocalDate.parse(project.getEndDate(), DATE_FMT);
                long daysLeft = ChronoUnit.DAYS.between(today, end);
                eta = end.toString();
                if (daysLeft < 7 && pct < 80) { risk = "HIGH"; riskFactors.add("Less than 7 days remaining, " + pct + "% complete."); }
                else if (daysLeft < 14 && pct < 60) { risk = "MEDIUM"; riskFactors.add("Less than 14 days remaining, " + pct + "% complete."); }
            } catch (Exception e) { log.warn("Date parse error"); }
        }

        ProjectHealthDTO projectHealth = ProjectHealthDTO.builder()
                .projectCode(projectCode).completionPercentage(pct)
                .estimatedCompletionDate(eta).riskLevel(risk).riskFactors(riskFactors)
                .build();

        // ── Employee Workloads ─────────────────────────────────
        Map<String, List<TaskDTO>> byEmployee = tasks.stream()
                .filter(t -> t.getAssignedEmployee() != null)
                .collect(Collectors.groupingBy(TaskDTO::getAssignedEmployee));

        List<EmployeeWorkloadDTO> workloads = new ArrayList<>();
        for (Map.Entry<String, List<TaskDTO>> entry : byEmployee.entrySet()) {
            String emp = entry.getKey();
            List<TaskDTO> empTasks = entry.getValue();
            int active = (int) empTasks.stream().filter(t -> !"COMPLETED".equalsIgnoreCase(t.getTaskStatus())).count();
            int done = (int) empTasks.stream().filter(t -> "COMPLETED".equalsIgnoreCase(t.getTaskStatus())).count();
            String status = active > 7 ? "OVERLOADED" : active > 4 ? "BUSY" : "NORMAL";

            workloads.add(EmployeeWorkloadDTO.builder()
                    .username(emp).fullName(emp).activeTasks(active)
                    .completedTasks(done).avgCompletionDays(0).status(status)
                    .build());
        }

        // ── Bottlenecks ─────────────────────────────────────────
        List<BottleneckDTO> bottlenecks = tasks.stream()
                .filter(t -> "IN_PROGRESS".equalsIgnoreCase(t.getTaskStatus()))
                .filter(t -> {
                    if (t.getAssignedDate() == null) return false;
                    try { return ChronoUnit.DAYS.between(LocalDate.parse(t.getAssignedDate(), DATE_FMT), today) > 7; }
                    catch (Exception e) { return false; }
                })
                .map(t -> {
                    int days = 0;
                    try { days = (int) ChronoUnit.DAYS.between(LocalDate.parse(t.getAssignedDate(), DATE_FMT), today); }
                    catch (Exception ignored) {}
                    return BottleneckDTO.builder()
                            .taskCode(t.getTaskCode()).taskSubject(t.getTaskSubject())
                            .daysInProgress(days).assignedEmployee(t.getAssignedEmployee())
                            .suggestion("This task has been IN_PROGRESS for " + days + " days. Consider reassigning or splitting.")
                            .build();
                })
                .collect(Collectors.toList());

        return WorkloadAnalyticsDTO.builder()
                .projectHealth(projectHealth)
                .employeeWorkloads(workloads)
                .bottlenecks(bottlenecks)
                .build();
    }

    private ProjectDTO fetchProject(String projectCode) {
        try {
            ResponseEntity<FeignResponseWrapper> resp = projectClient.getProject(projectCode);
            if (resp.getBody() != null && resp.getBody().isSuccess()) {
                return objectMapper.convertValue(resp.getBody().getData(), ProjectDTO.class);
            }
        } catch (Exception e) { log.error("Failed to fetch project", e); }
        return null;
    }

    private List<TaskDTO> fetchTasksByProject(String projectCode) {
        try {
            ResponseEntity<FeignResponseWrapper> resp = taskClient.getTasksByProject(projectCode);
            if (resp.getBody() != null && resp.getBody().isSuccess()) {
                return objectMapper.convertValue(resp.getBody().getData(), new TypeReference<List<TaskDTO>>() {});
            }
        } catch (Exception e) { log.error("Failed to fetch tasks", e); }
        return Collections.emptyList();
    }

}
