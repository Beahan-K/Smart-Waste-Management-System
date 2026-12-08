package com.smartwaste.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Clean page URLs (/login, /dashboard ...) that show the HTML files in src/main/resources/static. */
@Controller
public class PageController {

    @GetMapping("/")
    public String home() { return "forward:/index.html"; }

    @GetMapping("/login")
    public String login() { return "forward:/login.html"; }

    @GetMapping("/register")
    public String register() { return "forward:/register.html"; }

    @GetMapping("/forgot-password")
    public String forgotPassword() { return "forward:/forgot-password.html"; }

    @GetMapping("/dashboard")
    public String dashboard() { return "forward:/dashboard.html"; }

    @GetMapping("/report")
    public String report() { return "forward:/report.html"; }

    @GetMapping("/complaints")
    public String complaints() { return "forward:/complaints.html"; }

    @GetMapping("/complaints/{id:\\d+}")
    public String complaint() { return "forward:/complaint.html"; }

    @GetMapping("/track")
    public String track() { return "forward:/track.html"; }

    @GetMapping("/profile")
    public String profile() { return "forward:/profile.html"; }

    @GetMapping("/assistant")
    public String assistant() { return "forward:/assistant.html"; }

    @GetMapping("/notifications")
    public String notifications() { return "forward:/notifications.html"; }

    @GetMapping("/admin/login")
    public String adminLogin() { return "forward:/admin/login.html"; }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() { return "forward:/admin/dashboard.html"; }

    @GetMapping("/admin/complaints")
    public String adminComplaints() { return "forward:/admin/complaints.html"; }

    @GetMapping("/admin/complaints/{id:\\d+}")
    public String adminComplaint() { return "forward:/admin/complaint.html"; }

    @GetMapping("/admin/analytics")
    public String adminAnalytics() { return "forward:/admin/analytics.html"; }

    @GetMapping("/admin/decision-support")
    public String adminDecisionSupport() { return "forward:/admin/decision-support.html"; }

    @GetMapping("/admin/officers")
    public String adminOfficers() { return "forward:/admin/officers.html"; }
}
