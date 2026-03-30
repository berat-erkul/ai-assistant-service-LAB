package com.cydeo.dto.response;

import lombok.*;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class AssignmentSuggestionDTO {
    private String projectCode;
    private List<EmployeeRecommendation> recommendations;
}
