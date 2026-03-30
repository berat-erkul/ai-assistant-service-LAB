package com.cydeo.dto.response;

import lombok.*;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SearchFilters {
    private String status;
    private String dateRange;
    private String keyword;
    private String assignedEmployee;
    private String projectCode;
}
