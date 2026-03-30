package com.cydeo.controller;

import com.cydeo.dto.request.AssignmentRequest;
import com.cydeo.dto.response.AssignmentSuggestionDTO;
import com.cydeo.dto.wrapper.ResponseWrapper;
import com.cydeo.service.SmartAssignmentService;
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
@Tag(name = "SmartAssignmentController", description = "AI-powered task assignment recommendations")
public class SmartAssignmentController {

    private final SmartAssignmentService smartAssignmentService;

    public SmartAssignmentController(SmartAssignmentService smartAssignmentService) {
        this.smartAssignmentService = smartAssignmentService;
    }

    @RolesAllowed("Manager")
    @PostMapping("/suggest-assignee")
    @Operation(summary = "Suggest the best employee for a task based on workload and project familiarity.")
    public ResponseEntity<ResponseWrapper> suggestAssignee(@Valid @RequestBody AssignmentRequest request) {

        AssignmentSuggestionDTO suggestion = smartAssignmentService.suggestAssignee(request);

        return ResponseEntity.ok(ResponseWrapper.builder()
                .success(true)
                .statusCode(HttpStatus.OK)
                .message("Assignment suggestions generated successfully.")
                .data(suggestion)
                .build());
    }

}
