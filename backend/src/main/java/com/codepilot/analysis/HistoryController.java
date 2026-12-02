package com.codepilot.analysis;

import com.codepilot.analysis.dto.ActivityResponse;
import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.dto.AnalysisSummaryResponse;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.Language;
import com.codepilot.common.PageResponse;
import com.codepilot.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Analysis history")
public class HistoryController {

    private final HistoryService service;

    public HistoryController(HistoryService service) {
        this.service = service;
    }

    @GetMapping("/analyses")
    @Operation(summary = "Search and filter the current user's analyses")
    public PageResponse<AnalysisSummaryResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) AnalysisType type,
            @RequestParam(required = false) Language language,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long repositoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(CurrentUser.id(), new HistoryService.Filter(q, type, language, from, to, repositoryId),
                page, size);
    }

    @GetMapping("/analyses/{id}")
    @Operation(summary = "Get one analysis with findings, tests and follow-up messages")
    public AnalysisDetailResponse get(@PathVariable Long id) {
        return service.get(CurrentUser.id(), id);
    }

    @DeleteMapping("/analyses/{id}")
    @Operation(summary = "Delete one of the current user's analyses")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(CurrentUser.id(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/activity")
    @Operation(summary = "Recent activity timeline")
    public List<ActivityResponse> activity(@RequestParam(defaultValue = "15") int limit) {
        return service.recentActivity(CurrentUser.id(), limit);
    }
}
