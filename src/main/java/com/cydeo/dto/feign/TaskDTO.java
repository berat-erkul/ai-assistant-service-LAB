package com.cydeo.dto.feign;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TaskDTO {

    private String taskCode;
    private String taskSubject;
    private String taskDetail;
    private String taskStatus;
    private String assignedDate;
    private String projectCode;
    private String assignedEmployee;
    private String assignedManager;
    private String lastUpdateDateTime;

}
