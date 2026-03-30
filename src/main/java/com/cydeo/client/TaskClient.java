package com.cydeo.client;

import com.cydeo.dto.feign.FeignResponseWrapper;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(value = "task-service")
public interface TaskClient {

    @GetMapping("/api/v1/task/read/all/{projectCode}")
    ResponseEntity<FeignResponseWrapper> getTasksByProject(@PathVariable("projectCode") String projectCode);

    @GetMapping("/api/v1/task/read/employee/pending-tasks")
    ResponseEntity<FeignResponseWrapper> getPendingTasks();

    @GetMapping("/api/v1/task/read/employee/archive")
    ResponseEntity<FeignResponseWrapper> getArchivedTasks();

    @GetMapping("/api/v1/task/count/project/{projectCode}")
    ResponseEntity<FeignResponseWrapper> getCountsByProject(@PathVariable("projectCode") String projectCode);

    @GetMapping("/api/v1/task/count/employee/{assignedEmployee}")
    ResponseEntity<FeignResponseWrapper> getNonCompletedCountByEmployee(@PathVariable("assignedEmployee") String assignedEmployee);

}
