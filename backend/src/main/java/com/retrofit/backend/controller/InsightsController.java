package com.retrofit.backend.controller;

import com.retrofit.backend.dto.InsightsDtos.InsightsResult;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.InsightsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Insights: ce porți de fapt (din Outfit Journal + prețuri). */
@RestController
public class InsightsController {

    private final InsightsService insights;

    public InsightsController(InsightsService insights) {
        this.insights = insights;
    }

    @GetMapping("/api/insights")
    public InsightsResult insights(@AuthenticationPrincipal AuthenticatedUser me) {
        return insights.insights(me.id());
    }
}
