package com.cydeo.controller;

import com.cydeo.dto.response.WorkloadAnalyticsDTO;
import com.cydeo.dto.wrapper.ResponseWrapper;
import com.cydeo.service.WorkloadAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.security.RolesAllowed;

@CrossOrigin(origins = "http://localhost:8762")
@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "WorkloadAnalyticsController", description = "Workload analytics and bottleneck detection")
public class WorkloadAnalyticsController {

    private final WorkloadAnalyticsService workloadAnalyticsService;

    public WorkloadAnalyticsController(WorkloadAnalyticsService workloadAnalyticsService) {
        this.workloadAnalyticsService = workloadAnalyticsService;
    }

    @RolesAllowed({"Manager", "Admin"})
    @GetMapping("/analytics/workload")
    @Operation(summary = "Analyze workload distribution and detect bottlenecks for a project.")
    public ResponseEntity<ResponseWrapper> getWorkloadAnalytics(@RequestParam("projectCode") String projectCode) {

        WorkloadAnalyticsDTO analytics = workloadAnalyticsService.analyze(projectCode);

        return ResponseEntity.ok(ResponseWrapper.builder()
                .success(true)
                .statusCode(HttpStatus.OK)
                .message("Workload analytics generated successfully.")
                .data(analytics)
                .build());
    }

}
