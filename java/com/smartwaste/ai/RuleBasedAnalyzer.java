package com.smartwaste.ai;

import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.model.Priority;
import com.smartwaste.model.WasteCategory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Transparent, keyword-based analysis used when no AI service is configured (or when it is unreachable).
 *
 * This is NOT machine learning. It counts keywords and adds up points, and it always labels its output
 * "RULE_BASED_FALLBACK" so nobody mistakes it for an AI model. It never invents a confidence score.
 */
public class RuleBasedAnalyzer {

    public static final String SOURCE = "RULE_BASED_FALLBACK";

    // Order matters: when two categories tie, the earlier (more specific) one wins.
    private static final Map<WasteCategory, List<String>> CATEGORY_KEYWORDS = new LinkedHashMap<>();

    static {
        CATEGORY_KEYWORDS.put(WasteCategory.MEDICAL, List.of("medical", "biomedical", "syringe", "needle",
                "bandage", "surgical", "hospital waste", "medicine", "blood", "pharmacy"));
        CATEGORY_KEYWORDS.put(WasteCategory.E_WASTE, List.of("e-waste", "ewaste", "electronic", "battery",
                "batteries", "computer", "monitor", "laptop", "mobile phone", "circuit board", "television",
                "charger", "refrigerator", "fridge", "cable"));
        CATEGORY_KEYWORDS.put(WasteCategory.PLASTIC, List.of("plastic", "polythene", "bottle", "wrapper",
                "thermocol", "styrofoam", "carry bag", "packet"));
        CATEGORY_KEYWORDS.put(WasteCategory.FOOD, List.of("food", "rotten", "vegetable", "leftover", "kitchen waste",
                "fruit", "meat", "fish", "organic", "biodegradable"));
        CATEGORY_KEYWORDS.put(WasteCategory.CONSTRUCTION, List.of("construction", "debris", "rubble", "cement",
                "brick", "sand", "demolition", "concrete", "tile"));
        CATEGORY_KEYWORDS.put(WasteCategory.OVERFLOWING_BIN, List.of("overflow", "overflowing", "overflowed",
                "dustbin", "bin", "dumpster", "container"));
        CATEGORY_KEYWORDS.put(WasteCategory.ILLEGAL_DUMPING, List.of("illegal", "dumped", "dumping", "dump",
                "vacant plot", "empty plot", "open plot", "unauthorized", "unauthorised"));
        CATEGORY_KEYWORDS.put(WasteCategory.STREET, List.of("street", "road", "footpath", "pavement", "sweeping",
                "litter", "junction", "roadside"));
        CATEGORY_KEYWORDS.put(WasteCategory.HOUSEHOLD, List.of("household", "domestic", "garbage", "not collected",
                "door-to-door", "collection", "kitchen"));
    }

    private static final List<String> SENSITIVE_PLACES = List.of("school", "college", "hospital", "clinic",
            "playground", "park", "children", "child", "kids", "temple", "church", "mosque", "market", "bus stand",
            "bus stop", "railway station", "drinking water", "lake", "river", "canal", "drain");

    private static final List<String> URGENCY_WORDS = List.of("foul smell", "smell", "stench", "odour", "odor",
            "stink", "disease", "mosquito", "rat", "rodent", "infection", "hazard", "hazardous", "toxic",
            "burning", "fire", "smoke", "sewage", "blocked", "blocking", "health");

    private static final List<String> DURATION_WORDS = List.of("days", "week", "month", "since", "long time",
            "repeatedly", "again and again");

    private static final List<String> SCALE_WORDS = List.of("large amount", "huge", "heap", "pile", "tonne",
            "truck", "spreading", "entire", "massive");

    public AiAnalysis analyze(String title, WasteCategory userCategory, String description, String location) {
        String text = (safe(title) + " " + safe(description) + " " + safe(location)).toLowerCase(Locale.ROOT);

        // 1) Category: the category with the most keyword hits; fall back to what the citizen selected.
        WasteCategory best = null;
        int bestHits = 0;
        for (Map.Entry<WasteCategory, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            int hits = matches(text, entry.getValue()).size();
            if (hits > bestHits) {
                best = entry.getKey();
                bestHits = hits;
            }
        }
        WasteCategory category = best != null ? best : (userCategory != null ? userCategory : WasteCategory.OTHER);

        // 2) Priority: add points for risk factors.
        int score = 0;
        List<String> factors = new ArrayList<>();

        int base = baseScore(category);
        if (base > 0) {
            score += base;
            factors.add("category is " + category.label() + " (needs careful handling)");
        }
        List<String> sensitive = matches(text, SENSITIVE_PLACES);
        if (!sensitive.isEmpty()) {
            score += 2;
            factors.add("sensitive location mentioned (" + sensitive.get(0) + ")");
        }
        List<String> urgency = matches(text, URGENCY_WORDS);
        if (!urgency.isEmpty()) {
            score += 2;
            factors.add("urgency wording (" + urgency.get(0) + ")");
        }
        List<String> duration = matches(text, DURATION_WORDS);
        if (!duration.isEmpty()) {
            score += 1;
            factors.add("long duration mentioned (" + duration.get(0) + ")");
        }
        List<String> scale = matches(text, SCALE_WORDS);
        if (!scale.isEmpty()) {
            score += 1;
            factors.add("large quantity mentioned (" + scale.get(0) + ")");
        }

        Priority priority;
        if (score >= 6) priority = Priority.CRITICAL;
        else if (score >= 4) priority = Priority.HIGH;
        else if (score >= 2) priority = Priority.MEDIUM;
        else priority = Priority.LOW;

        String reason = factors.isEmpty()
                ? "No urgency, sensitive-location or high-impact keywords were found."
                : "Keyword-based estimate: " + String.join("; ", factors) + ".";

        return new AiAnalysis(category.name(), priority.name(), summarize(description),
                suggestedAction(category, priority), shorten(reason, 290), null, SOURCE, null);
    }

    private static int baseScore(WasteCategory category) {
        return switch (category) {
            case MEDICAL -> 4;
            case E_WASTE -> 2;
            case CONSTRUCTION, OVERFLOWING_BIN, ILLEGAL_DUMPING, FOOD -> 1;
            default -> 0;
        };
    }

    static String suggestedAction(WasteCategory category, Priority priority) {
        String action = switch (category) {
            case MEDICAL -> "Send a trained biomedical-waste handling team to secure and remove the waste, and keep the public away until it is cleared.";
            case E_WASTE -> "Assign an authorized e-waste collection team.";
            case OVERFLOWING_BIN -> "Schedule immediate bin clearance and inspect the collection frequency for this location.";
            case PLASTIC -> "Assign sanitation workers to collect and segregate the plastic waste and check for a repeat-dumping source.";
            case FOOD -> "Arrange prompt collection of the organic waste before it decays and check nearby bin collection timings.";
            case CONSTRUCTION -> "Dispatch a debris-removal vehicle and identify the source so the responsible party can be notified.";
            case ILLEGAL_DUMPING -> "Inspect the site, clear the dumped waste, and consider signage or monitoring to prevent repeat dumping.";
            case STREET -> "Schedule street sweeping and litter pickup for the reported stretch.";
            default -> "Assign sanitation workers to inspect and clear the reported location.";
        };
        return priority == Priority.CRITICAL ? "Urgent: " + action : action;
    }

    static String summarize(String description) {
        String clean = safe(description).trim().replaceAll("\\s+", " ");
        String firstSentence = clean.split("(?<=[.!?])\\s+", 2)[0];
        return shorten(firstSentence, 200);
    }

    static String shorten(String text, int max) {
        if (text.length() <= max) return text;
        int cut = text.lastIndexOf(' ', max - 1);
        if (cut < max / 2) cut = max - 1;
        return text.substring(0, cut).trim() + "…";
    }

    private static List<String> matches(String text, List<String> keywords) {
        List<String> found = new ArrayList<>();
        for (String keyword : keywords) {
            // whole word, with an optional plural ending: "syringe" also matches "syringes"
            Pattern p = Pattern.compile("\\b" + Pattern.quote(keyword) + "(?:s|es)?\\b");
            if (p.matcher(text).find()) {
                found.add(keyword);
            }
        }
        return found;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
