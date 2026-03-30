package com.cydeo.service;

import com.cydeo.dto.request.TaskGenerationRequest;
import com.cydeo.dto.response.SuggestedTask;
import com.cydeo.dto.response.TaskSuggestionDTO;
import com.cydeo.exception.AiServiceException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class TaskGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(TaskGeneratorService.class);

    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;

    public TaskGeneratorService(GeminiService geminiService) {
        this.geminiService = geminiService;
        this.objectMapper = new ObjectMapper();
    }

    public TaskSuggestionDTO generateTasks(TaskGenerationRequest request) {

        String prompt = buildPrompt(request);
        String aiResponse = geminiService.generate(prompt);

        List<SuggestedTask> tasks = parseResponse(aiResponse);

        return TaskSuggestionDTO.builder()
                .projectCode(request.getProjectCode())
                .suggestedTasks(tasks)
                .build();
    }

    private String buildPrompt(TaskGenerationRequest request) {
        return "You are a project management assistant. Generate exactly " + request.getTaskCount()
                + " task suggestions for a software project.\n\n"
                + "Project Description: " + request.getProjectDescription() + "\n\n"
                + "IMPORTANT CONSTRAINTS:\n"
                + "- taskSubject must be max 16 characters\n"
                + "- taskDetail should be a clear 1-2 sentence description\n"
                + "- estimatedDays should be realistic (1-14 days)\n"
                + "- priority should be HIGH, MEDIUM, or LOW\n\n"
                + "Return ONLY a valid JSON array, no markdown, no explanation. Example format:\n"
                + "[\n"
                + "  {\"taskSubject\": \"Login API\", \"taskDetail\": \"Create authentication REST endpoints.\", \"estimatedDays\": 3, \"priority\": \"HIGH\"},\n"
                + "  {\"taskSubject\": \"User Profile\", \"taskDetail\": \"Build user profile page.\", \"estimatedDays\": 2, \"priority\": \"MEDIUM\"}\n"
                + "]";
    }

    private List<SuggestedTask> parseResponse(String response) {
        try {
            // Extract JSON array from response (in case AI wraps it)
            String json = response.trim();
            int start = json.indexOf('[');
            int end = json.lastIndexOf(']');
            if (start >= 0 && end > start) {
                json = json.substring(start, end + 1);
            }
            return objectMapper.readValue(json, new TypeReference<List<SuggestedTask>>() {});
        } catch (Exception e) {
            log.error("Failed to parse AI response: {}", response, e);
            // Return a single fallback task
            return Collections.singletonList(SuggestedTask.builder()
                    .taskSubject("Review Scope")
                    .taskDetail("AI could not generate tasks. Please describe the project in more detail and try again.")
                    .estimatedDays(1)
                    .priority("LOW")
                    .build());
        }
    }

}
