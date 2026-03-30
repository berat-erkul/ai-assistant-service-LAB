package com.cydeo.dto.feign;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProjectDTO {

    private String projectName;
    private String projectCode;
    private String assignedManager;
    private String startDate;
    private String endDate;
    private String projectDetail;
    private String projectStatus;
    private Integer completedTaskCount;
    private Integer nonCompletedTaskCount;

}
