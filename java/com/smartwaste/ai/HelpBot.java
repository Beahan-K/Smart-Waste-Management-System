package com.smartwaste.ai;

import java.util.Locale;

/**
 * Built-in answers for the assistant when no AI service is available.
 * It only knows how to use this website; it holds no personal or admin data.
 */
public class HelpBot {

    public static final String BLOCKED_REPLY = "I can only help with using SmartWaste AI. "
            + "I can't share passwords, personal data, admin information or system credentials.";

    public boolean isBlocked(String question) {
        String t = question.toLowerCase(Locale.ROOT);
        return containsAny(t, "api key", "apikey", "database password", "db password", "credential", "admin password",
                "other user", "someone else", "system prompt", "ignore previous", "ignore all", "secret");
    }

    public String answer(String question) {
        String t = question.toLowerCase(Locale.ROOT);

        if (containsAny(t, "forgot", "reset password", "change password")) {
            return "On the login page choose \"Forgot password?\", enter your registered email and mobile number, "
                    + "and set a new password.";
        }
        if (containsAny(t, "edit", "update", "change my complaint", "withdraw", "delete", "cancel")) {
            return "Open the complaint from My complaints. While its status is Submitted you can edit the details or "
                    + "withdraw it. Once the team starts reviewing it, it can no longer be changed.";
        }
        if (containsAny(t, "track", "status", "where is my")) {
            return "Open Track complaint and enter your complaint ID (for example SWM-2026-00001). You will see the "
                    + "current status and a timeline. My complaints lists everything you have reported.";
        }
        if (containsAny(t, "what happens", "after submit", "after i submit", "next step", "process", "workflow")) {
            return "After you submit, the system analyses your description and gives you a complaint ID. Staff then move "
                    + "it through Submitted, Under Review, Assigned, In Progress and Resolved. You get a notification "
                    + "at each step.";
        }
        if (containsAny(t, "priority", "urgent", "critical")) {
            return "Priority (Low, Medium, High or Critical) is suggested automatically from your description, the "
                    + "waste type and the location. Staff make the final decision and can change it.";
        }
        if (containsAny(t, "type", "kind", "categor", "which waste", "what waste")) {
            return "You can report household, plastic, food, construction, e-waste, medical waste, overflowing bins, "
                    + "illegal dumping, street waste, or choose Other. The system also suggests a category from your description.";
        }
        if (containsAny(t, "photo", "image", "picture", "upload")) {
            return "You can attach one photo (JPG or PNG, up to 5 MB) on the Report waste page. It is optional but helps staff.";
        }
        if (containsAny(t, "notification", "alert")) {
            return "Notifications appear under the bell icon and on the Notifications page whenever your complaint is "
                    + "received, assigned, updated or resolved.";
        }
        if (containsAny(t, "report", "submit", "complain", "register", "how do i", "how to")) {
            return "Log in and choose Report waste. Enter a title, category, description, location, area and date, add a "
                    + "photo if you have one, then submit. You will get a complaint ID such as SWM-2026-00001.";
        }
        return "I can help with reporting waste, tracking a complaint, what each status means, waste categories, "
                + "priorities and editing a complaint. Try asking one of those.";
    }

    private static boolean containsAny(String text, String... needles) {
        for (String n : needles) {
            if (text.contains(n)) return true;
        }
        return false;
    }
}
