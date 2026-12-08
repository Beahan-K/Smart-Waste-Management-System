package com.smartwaste.dto;

/** source is AI_MODEL or RULE_BASED_FALLBACK so the screen can label where the answer came from. */
public record ChatReply(String reply, String source) {
}
