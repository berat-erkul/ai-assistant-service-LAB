package com.cydeo.dto.response;

import lombok.*;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class BottleneckDTO {
    private String taskCode;
    private String taskSubject;
    private int daysInProgress;
    private String assignedEmployee;
    private String suggestion;
}
