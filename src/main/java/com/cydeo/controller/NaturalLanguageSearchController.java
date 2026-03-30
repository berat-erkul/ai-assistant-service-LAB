package com.cydeo.controller;

import com.cydeo.dto.request.SearchRequest;
import com.cydeo.dto.response.SearchResultDTO;
import com.cydeo.dto.wrapper.ResponseWrapper;
import com.cydeo.service.NaturalLanguageSearchService;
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
@Tag(name = "NaturalLanguageSearchController", description = "Natural language task search using AI")
public class NaturalLanguageSearchController {

    private final NaturalLanguageSearchService searchService;

    public NaturalLanguageSearchController(NaturalLanguageSearchService searchService) {
        this.searchService = searchService;
    }

    @RolesAllowed({"Manager", "Employee"})
    @PostMapping("/search")
    @Operation(summary = "Search tasks using natural language queries powered by AI.")
    public ResponseEntity<ResponseWrapper> search(@Valid @RequestBody SearchRequest request) {

        SearchResultDTO result = searchService.search(request);

        return ResponseEntity.ok(ResponseWrapper.builder()
                .success(true)
                .statusCode(HttpStatus.OK)
                .message("Search completed successfully.")
                .data(result)
                .build());
    }

}
