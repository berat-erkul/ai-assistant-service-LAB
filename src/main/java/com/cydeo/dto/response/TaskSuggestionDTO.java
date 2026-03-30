package com.cydeo.dto.response;

import lombok.*;
import java.util.List;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class TaskSuggestionDTO {
    private String projectCode;
    private List<SuggestedTask> suggestedTasks;
}
