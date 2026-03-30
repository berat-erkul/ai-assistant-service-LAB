package com.cydeo.dto.response;

import lombok.*;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SuggestedTask {
    private String taskSubject;
    private String taskDetail;
    private int estimatedDays;
    private String priority;
}
