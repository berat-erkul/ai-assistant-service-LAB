package com.cydeo.client;

import com.cydeo.dto.feign.FeignResponseWrapper;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(value = "project-service")
public interface ProjectClient {

    @GetMapping("/api/v1/project/read/{projectCode}")
    ResponseEntity<FeignResponseWrapper> getProject(@PathVariable("projectCode") String projectCode);

    @GetMapping("/api/v1/project/read/all/details")
    ResponseEntity<FeignResponseWrapper> getAllProjectsWithDetails();

    @GetMapping("/api/v1/project/read/all/manager")
    ResponseEntity<FeignResponseWrapper> getManagerProjects();

    @GetMapping("/api/v1/project/read/manager/{projectCode}")
    ResponseEntity<FeignResponseWrapper> getManagerByProject(@PathVariable("projectCode") String projectCode);

}
