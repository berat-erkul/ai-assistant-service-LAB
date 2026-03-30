package com.cydeo.dto.request;

import lombok.*;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskGenerationRequest {

    @NotBlank(message = "Project code is required.")
    private String projectCode;

    @NotBlank(message = "Project description is required.")
    private String projectDescription;

    @Min(value = 1, message = "Task count must be at least 1.")
    @Max(value = 20, message = "Task count must be at most 20.")
    private int taskCount;

}
