package com.cydeo.dto.response;

import lombok.*;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ProjectHealthDTO {
    private String projectCode;
    private int completionPercentage;
    private String estimatedCompletionDate;
    private String riskLevel;
    private List<String> riskFactors;
}
