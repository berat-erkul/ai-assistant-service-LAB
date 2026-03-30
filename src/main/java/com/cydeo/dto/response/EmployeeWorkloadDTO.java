package com.cydeo.dto.response;

import lombok.*;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class EmployeeWorkloadDTO {
    private String username;
    private String fullName;
    private int activeTasks;
    private int completedTasks;
    private double avgCompletionDays;
    private String status;
}
