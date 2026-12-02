package com.codepilot.analytics;

import com.codepilot.analytics.dto.AnalyticsResponse;
import com.codepilot.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Aggregated statistics for the current user's analyses")
    public AnalyticsResponse overview(@RequestParam(defaultValue = "30") int days) {
        return service.overview(CurrentUser.id(), days);
    }
}
