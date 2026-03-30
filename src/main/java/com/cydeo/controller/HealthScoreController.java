package com.cydeo.controller;

import com.cydeo.dto.response.HealthScoreDTO;
import com.cydeo.dto.wrapper.ResponseWrapper;
import com.cydeo.service.HealthScoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.security.RolesAllowed;

@CrossOrigin(origins = "http://localhost:8762")
@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "HealthScoreController", description = "Project health scoring endpoints")
public class HealthScoreController {

    private final HealthScoreService healthScoreService;

    public HealthScoreController(HealthScoreService healthScoreService) {
        this.healthScoreService = healthScoreService;
    }

    @RolesAllowed({"Manager", "Admin"})
    @GetMapping("/health-score/{projectCode}")
    @Operation(summary = "Calculate health score (0-100) for a project.")
    public ResponseEntity<ResponseWrapper> getHealthScore(@PathVariable("projectCode") String projectCode) {

        HealthScoreDTO healthScore = healthScoreService.calculateHealthScore(projectCode);

        return ResponseEntity.ok(ResponseWrapper.builder()
                .success(true)
                .statusCode(HttpStatus.OK)
                .message("Health score calculated successfully.")
                .data(healthScore)
                .build());
    }

}
