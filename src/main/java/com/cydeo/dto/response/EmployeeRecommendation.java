package com.cydeo.dto.response;

import lombok.*;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class EmployeeRecommendation {
    private String username;
    private String fullName;
    private double score;
    private String reason;
}
