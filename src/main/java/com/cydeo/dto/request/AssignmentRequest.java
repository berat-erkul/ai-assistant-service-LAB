package com.cydeo.dto.request;

import lombok.*;

import javax.validation.constraints.NotBlank;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentRequest {

    @NotBlank(message = "Project code is required.")
    private String projectCode;

    private String taskSubject;
    private String taskDetail;

}
