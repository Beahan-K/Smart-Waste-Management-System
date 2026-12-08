package com.smartwaste.ai;

import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.model.WasteCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleBasedAnalyzerTest {

    private final RuleBasedAnalyzer analyzer = new RuleBasedAnalyzer();

    @Test
    void medicalWasteNearPlaygroundIsCritical() {
        AiAnalysis result = analyzer.analyze("Medical waste near playground", WasteCategory.OTHER,
                "Used syringes and bandages found near a children's playground.", "Park Road");
        assertEquals("MEDICAL", result.aiCategory());
        assertEquals("CRITICAL", result.aiPriority());
        assertTrue(result.suggestedAction().startsWith("Urgent:"));
    }

    @Test
    void plasticWasteNearSchoolIsMedium() {
        AiAnalysis result = analyzer.analyze("Plastic waste at school", WasteCategory.OTHER,
                "There is a large amount of plastic waste dumped near the school gate.", "Main Street");
        assertEquals("PLASTIC", result.aiCategory());
        assertEquals("MEDIUM", result.aiPriority());
    }

    @Test
    void eWasteIsDetected() {
        AiAnalysis result = analyzer.analyze("Old electronics", WasteCategory.OTHER,
                "Old computer monitors and batteries dumped behind the shop.", "Bazaar lane");
        assertEquals("E_WASTE", result.aiCategory());
        assertEquals("Assign an authorized e-waste collection team.", result.suggestedAction());
    }

    @Test
    void overflowingBinNearMarketWithSmellIsHigh() {
        AiAnalysis result = analyzer.analyze("Bin problem", WasteCategory.OTHER,
                "Overflowing dustbin near the market with foul smell.", "Market road");
        assertEquals("OVERFLOWING_BIN", result.aiCategory());
        assertEquals("HIGH", result.aiPriority());
    }

    @Test
    void minorLitterIsLow() {
        AiAnalysis result = analyzer.analyze("Paper cups", WasteCategory.STREET,
                "A few paper cups on the street.", "Second cross");
        assertEquals("LOW", result.aiPriority());
    }

    @Test
    void usesCitizenCategoryWhenNoKeywordsMatch() {
        AiAnalysis result = analyzer.analyze("Please help", WasteCategory.HOUSEHOLD,
                "Something is wrong here, please help.", "Near my home");
        assertEquals("HOUSEHOLD", result.aiCategory());
        assertEquals("LOW", result.aiPriority());
    }

    @Test
    void fallbackIsLabelledAndHasNoFakeConfidence() {
        AiAnalysis result = analyzer.analyze("Test", WasteCategory.OTHER, "Some waste lying around.", "Somewhere");
        assertEquals("RULE_BASED_FALLBACK", result.source());
        assertNull(result.confidence());
        assertNotNull(result.aiSummary());
    }
}
