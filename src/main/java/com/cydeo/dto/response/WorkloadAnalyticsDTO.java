package com.cydeo.dto.response;

import lombok.*;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class WorkloadAnalyticsDTO {
    private ProjectHealthDTO projectHealth;
    private List<EmployeeWorkloadDTO> employeeWorkloads;
    private List<BottleneckDTO> bottlenecks;
}
