package com.cydeo.dto.response;

import lombok.*;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class HealthScoreDTO {
    private String projectCode;
    private int score;
    private String grade;
    private String summary;
    private List<String> improvements;
    private VelocityDTO velocity;
}
