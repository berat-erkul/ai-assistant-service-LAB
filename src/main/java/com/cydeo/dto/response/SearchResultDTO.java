package com.cydeo.dto.response;

import com.cydeo.dto.feign.TaskDTO;
import lombok.*;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class SearchResultDTO {
    private String interpretation;
    private SearchFilters filters;
    private List<TaskDTO> results;
}
