package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.dto.ChatReply;
import com.smartwaste.dto.ChatRequest;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.exception.ApiException;
import com.smartwaste.service.AIService;
import com.smartwaste.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AIController {
    private static final int MAX_CHAT_MESSAGES_PER_SESSION = 40;

    private final AIService ai;
    private final AdminService admin;

    public AIController(AIService ai, AdminService admin) {
        this.ai = ai;
        this.admin = admin;
    }

    /** Staff only: run the analysis again for a complaint. The result is advice; priority is not changed automatically. */
    @PostMapping("/analyze/{id:\\d+}")
    public AiAnalysis analyze(@PathVariable long id, HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return admin.reanalyze(staff, id);
    }

    /** Help assistant for logged-in users. It only knows how to use this website. */
    @PostMapping("/chat")
    public ChatReply chat(@RequestBody ChatRequest body, HttpServletRequest request) {
        AuthContext.get(request);
        String message = body.message() == null ? "" : body.message().trim();
        if (message.isEmpty()) {
            throw ApiException.badRequest("Type a question first.");
        }
        if (message.length() > 500) {
            throw ApiException.badRequest("Please keep your question under 500 characters.");
        }
        HttpSession session = request.getSession(false);
        int used = 0;
        if (session != null) {
            Object value = session.getAttribute("chatCount");
            used = value instanceof Integer count ? count : 0;
            if (used >= MAX_CHAT_MESSAGES_PER_SESSION) {
                throw new ApiException(429, "You have reached the assistant's message limit for this session. Please log in again later.");
            }
            session.setAttribute("chatCount", used + 1);
        }
        return ai.chat(message);
    }
}
