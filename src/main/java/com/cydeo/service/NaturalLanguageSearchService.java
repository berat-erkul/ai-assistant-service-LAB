package com.cydeo.service;

import com.cydeo.client.TaskClient;
import com.cydeo.dto.feign.FeignResponseWrapper;
import com.cydeo.dto.feign.TaskDTO;
import com.cydeo.dto.request.SearchRequest;
import com.cydeo.dto.response.SearchFilters;
import com.cydeo.dto.response.SearchResultDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NaturalLanguageSearchService {

    private static final Logger log = LoggerFactory.getLogger(NaturalLanguageSearchService.class);

    private final GeminiService geminiService;
    private final TaskClient taskClient;
    private final ObjectMapper objectMapper;

    public NaturalLanguageSearchService(GeminiService geminiService, TaskClient taskClient) {
        this.geminiService = geminiService;
        this.taskClient = taskClient;
        this.objectMapper = new ObjectMapper();
    }

    public SearchResultDTO search(SearchRequest request) {

        // 1. Ask AI to extract search filters from natural language
        String prompt = buildPrompt(request.getQuery());
        String aiResponse = geminiService.generate(prompt);
        SearchFilters filters = parseFilters(aiResponse);

        // 2. Fetch tasks and filter locally
        List<TaskDTO> allTasks = fetchAllTasks(request);
        List<TaskDTO> filtered = applyFilters(allTasks, filters);

        // 3. Build interpretation
        String interpretation = buildInterpretation(filters);

        return SearchResultDTO.builder()
                .interpretation(interpretation)
                .filters(filters)
                .results(filtered)
                .build();
    }

    private String buildPrompt(String query) {
        return "You are an assistant that parses natural language search queries about project tasks.\n\n"
                + "Parse this query: \"" + query + "\"\n\n"
                + "Extract the following fields (set null for fields not mentioned):\n"
                + "- status: OPEN, IN_PROGRESS, or COMPLETED\n"
                + "- keyword: any search keyword in the query\n"
                + "- assignedEmployee: employee email if mentioned\n"
                + "- projectCode: project code if mentioned (5 characters)\n"
                + "- dateRange: if the query mentions a time range, express it as 'last_7_days', 'last_30_days', 'today', or null\n\n"
                + "Return ONLY a valid JSON object, no markdown, no explanation. Example:\n"
                + "{\"status\":\"COMPLETED\",\"keyword\":\"login\",\"assignedEmployee\":null,\"projectCode\":null,\"dateRange\":\"last_7_days\"}";
    }

    private SearchFilters parseFilters(String response) {
        try {
            String json = response.trim();
            int start = json.indexOf('{');
            int end = json.lastIndexOf('}');
            if (start >= 0 && end > start) {
                json = json.substring(start, end + 1);
            }
            JsonNode node = objectMapper.readTree(json);
            return SearchFilters.builder()
                    .status(getTextOrNull(node, "status"))
                    .keyword(getTextOrNull(node, "keyword"))
                    .assignedEmployee(getTextOrNull(node, "assignedEmployee"))
                    .projectCode(getTextOrNull(node, "projectCode"))
                    .dateRange(getTextOrNull(node, "dateRange"))
                    .build();
        } catch (Exception e) {
            log.error("Failed to parse AI search response: {}", response, e);
            return SearchFilters.builder().keyword(response).build();
        }
    }

    private String getTextOrNull(JsonNode node, String field) {
        JsonNode val = node.get(field);
        if (val == null || val.isNull() || "null".equals(val.asText())) return null;
        return val.asText();
    }

    private List<TaskDTO> fetchAllTasks(SearchRequest request) {
        // For employee role, fetch pending + archived tasks
        // For manager role, this would need project context
        try {
            List<TaskDTO> pending = Collections.emptyList();
            List<TaskDTO> archived = Collections.emptyList();

            try {
                ResponseEntity<FeignResponseWrapper> resp = taskClient.getPendingTasks();
                if (resp.getBody() != null && resp.getBody().isSuccess()) {
                    pending = objectMapper.convertValue(resp.getBody().getData(),
                            new TypeReference<List<TaskDTO>>() {});
                }
            } catch (Exception ignored) {}

            try {
                ResponseEntity<FeignResponseWrapper> resp = taskClient.getArchivedTasks();
                if (resp.getBody() != null && resp.getBody().isSuccess()) {
                    archived = objectMapper.convertValue(resp.getBody().getData(),
                            new TypeReference<List<TaskDTO>>() {});
                }
            } catch (Exception ignored) {}

            List<TaskDTO> all = new java.util.ArrayList<>(pending);
            all.addAll(archived);
            return all;

        } catch (Exception e) {
            log.error("Failed to fetch tasks for search", e);
            return Collections.emptyList();
        }
    }

    private List<TaskDTO> applyFilters(List<TaskDTO> tasks, SearchFilters filters) {
        return tasks.stream()
                .filter(t -> {
                    if (filters.getStatus() != null && !filters.getStatus().equalsIgnoreCase(t.getTaskStatus())) return false;
                    if (filters.getKeyword() != null) {
                        String kw = filters.getKeyword().toLowerCase();
                        boolean matches = false;
                        if (t.getTaskSubject() != null && t.getTaskSubject().toLowerCase().contains(kw)) matches = true;
                        if (t.getTaskDetail() != null && t.getTaskDetail().toLowerCase().contains(kw)) matches = true;
                        if (t.getTaskCode() != null && t.getTaskCode().toLowerCase().contains(kw)) matches = true;
                        if (!matches) return false;
                    }
                    if (filters.getAssignedEmployee() != null
                            && !filters.getAssignedEmployee().equalsIgnoreCase(t.getAssignedEmployee())) return false;
                    if (filters.getProjectCode() != null
                            && !filters.getProjectCode().equalsIgnoreCase(t.getProjectCode())) return false;
                    return true;
                })
                .collect(Collectors.toList());
    }

    private String buildInterpretation(SearchFilters filters) {
        StringBuilder sb = new StringBuilder("Searching for tasks");
        if (filters.getStatus() != null) sb.append(" with status ").append(filters.getStatus());
        if (filters.getKeyword() != null) sb.append(" containing '").append(filters.getKeyword()).append("'");
        if (filters.getAssignedEmployee() != null) sb.append(" assigned to ").append(filters.getAssignedEmployee());
        if (filters.getProjectCode() != null) sb.append(" in project ").append(filters.getProjectCode());
        if (filters.getDateRange() != null) sb.append(" (").append(filters.getDateRange()).append(")");
        return sb.toString();
    }

}
