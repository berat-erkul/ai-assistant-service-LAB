package com.cydeo.client;

import com.cydeo.dto.wrapper.ResponseWrapper;
import com.cydeo.dto.request.AssignmentRequest;
import com.cydeo.dto.request.TaskGenerationRequest;
import com.cydeo.dto.request.SearchRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Feign Client to be used by other microservices (Task-Service, Project-Service)
 * to communicate with the AI-Assistant-Service using Eureka discovery.
 */
@FeignClient(value = "ai-assistant-service")
public interface AiAssistantClient {

    @PostMapping("/api/v1/ai/suggest-assignee")
    ResponseEntity<ResponseWrapper> suggestAssignee(@RequestBody AssignmentRequest request);

    @GetMapping("/api/v1/ai/health-score/{projectCode}")
    ResponseEntity<ResponseWrapper> getHealthScore(@PathVariable("projectCode") String projectCode);

    @GetMapping("/api/v1/ai/analytics/workload")
    ResponseEntity<ResponseWrapper> getWorkloadAnalytics(@RequestParam("projectCode") String projectCode);

    @PostMapping("/api/v1/ai/generate-tasks")
    ResponseEntity<ResponseWrapper> generateTasks(@RequestBody TaskGenerationRequest request);

    @PostMapping("/api/v1/ai/search")
    ResponseEntity<ResponseWrapper> search(@RequestBody SearchRequest request);

}
