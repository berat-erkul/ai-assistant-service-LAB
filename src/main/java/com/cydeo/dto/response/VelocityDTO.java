package com.cydeo.dto.response;

import lombok.*;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class VelocityDTO {
    private int last7Days;
    private int last30Days;
    private String trend;
}
