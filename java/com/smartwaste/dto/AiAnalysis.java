package com.smartwaste.dto;

import java.time.LocalDateTime;

/**
 * Result of analysing a complaint. source = AI_MODEL or RULE_BASED_FALLBACK.
 * confidence is only filled when a real AI model reports it (High/Medium/Low); otherwise null.
 */
public record AiAnalysis(String aiCategory, String aiPriority, String aiSummary, String suggestedAction,
                         String reason, String confidence, String source, LocalDateTime createdAt) {

    public AiAnalysis withCreatedAt(LocalDateTime time) {
        return new AiAnalysis(aiCategory, aiPriority, aiSummary, suggestedAction, reason, confidence, source, time);
    }
}
