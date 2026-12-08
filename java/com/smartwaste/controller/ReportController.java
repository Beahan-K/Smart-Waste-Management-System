package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    /** type = all | resolved | pending | area | category | priority */
    @GetMapping("/complaints.csv")
    public ResponseEntity<byte[]> csv(HttpServletRequest request,
                                      @RequestParam(name = "type", defaultValue = "all") String type) {
        AuthContext.requireStaff(request);
        ReportService.CsvFile file = reports.build(type);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.fileName() + "\"")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(file.content());
    }
}
