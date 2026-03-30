package com.cydeo.controller;

import com.cydeo.dto.request.TaskGenerationRequest;
import com.cydeo.dto.response.TaskSuggestionDTO;
import com.cydeo.dto.wrapper.ResponseWrapper;
import com.cydeo.service.TaskGeneratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.security.RolesAllowed;
import javax.validation.Valid;

@CrossOrigin(origins = "http://localhost:8762")
@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "TaskGeneratorController", description = "AI-powered task generation from project descriptions")
public class TaskGeneratorController {

    private final TaskGeneratorService taskGeneratorService;

    public TaskGeneratorController(TaskGeneratorService taskGeneratorService) {
        this.taskGeneratorService = taskGeneratorService;
    }

    @RolesAllowed("Manager")
    @PostMapping("/generate-tasks")
    @Operation(summary = "Generate task suggestions from a project description using AI.")
    public ResponseEntity<ResponseWrapper> generateTasks(@Valid @RequestBody TaskGenerationRequest request) {

        TaskSuggestionDTO suggestion = taskGeneratorService.generateTasks(request);

        return ResponseEntity.ok(ResponseWrapper.builder()
                .success(true)
                .statusCode(HttpStatus.OK)
                .message("Task suggestions generated successfully.")
                .data(suggestion)
                .build());
    }

}
