package com.codepilot.analysis;

import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.dto.CodeSubmissionRequest;
import com.codepilot.analysis.dto.ExplanationRequest;
import com.codepilot.analysis.dto.FollowUpRequest;
import com.codepilot.analysis.dto.TestGenerationRequest;
import com.codepilot.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analyses")
@Tag(name = "Code analysis")
public class AnalysisController {

    private final AnalysisService service;

    public AnalysisController(AnalysisService service) {
        this.service = service;
    }

    @PostMapping("/review")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "AI code review combined with deterministic static analysis")
    public AnalysisDetailResponse review(@Valid @RequestBody CodeSubmissionRequest request) {
        return service.review(CurrentUser.id(), request);
    }

    @PostMapping("/bugs")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Bug detection: confirmed static findings plus AI-identified potential issues")
    public AnalysisDetailResponse bugs(@Valid @RequestBody CodeSubmissionRequest request) {
        return service.detectBugs(CurrentUser.id(), request);
    }

    @PostMapping("/explain")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Explain code: overview, line-by-line, functions, algorithm, flow and dependencies")
    public AnalysisDetailResponse explain(@Valid @RequestBody ExplanationRequest request) {
        return service.explain(CurrentUser.id(), request);
    }

    @PostMapping("/tests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Generate unit tests (never executed on the server)")
    public AnalysisDetailResponse tests(@Valid @RequestBody TestGenerationRequest request) {
        return service.generateTests(CurrentUser.id(), request);
    }

    @PostMapping("/{id}/messages")
    @Operation(summary = "Ask a follow-up question about an analysed piece of code")
    public AnalysisDetailResponse followUp(@PathVariable Long id, @Valid @RequestBody FollowUpRequest request) {
        return service.followUp(CurrentUser.id(), id, request);
    }
}
