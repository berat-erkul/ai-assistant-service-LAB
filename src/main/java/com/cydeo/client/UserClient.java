package com.cydeo.client;

import com.cydeo.dto.feign.FeignResponseWrapper;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(value = "user-service")
public interface UserClient {

    @GetMapping("/api/v1/user/read/employees")
    ResponseEntity<FeignResponseWrapper> getEmployees();

}
