package com.cydeo.dto.wrapper;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import org.springframework.http.HttpStatus;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExceptionWrapper {

    private boolean success;
    private HttpStatus statusCode;
    private String message;
    private String path;

}
