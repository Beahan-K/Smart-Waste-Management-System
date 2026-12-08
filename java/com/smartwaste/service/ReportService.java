package com.smartwaste.service;

import com.smartwaste.dto.ComplaintSummary;
import com.smartwaste.dto.LabelCount;
import com.smartwaste.exception.ApiException;
import com.smartwaste.repository.AnalyticsRepository;
import com.smartwaste.repository.ComplaintRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Builds CSV reports for administrators. */
@Service
public class ReportService {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ComplaintRepository complaints;
    private final AnalyticsRepository analytics;

    public ReportService(ComplaintRepository complaints, AnalyticsRepository analytics) {
        this.complaints = complaints;
        this.analytics = analytics;
    }

    public record CsvFile(String fileName, byte[] content) {
    }

    /** type: all, resolved, pending, area, category or priority. */
    public CsvFile build(String typeInput) {
        String type = typeInput == null ? "all" : typeInput.trim().toLowerCase(Locale.ROOT);
        StringBuilder csv = new StringBuilder();

        switch (type) {
            case "all", "resolved", "pending" -> {
                csv.append("Complaint ID,Title,Category,Area,Location,Priority,Status,Citizen,Assigned officer,Created,Updated\n");
                for (ComplaintSummary c : complaints.findForReport(type)) {
                    row(csv, c.complaintCode(), c.title(), c.category(), c.area(), c.location(), c.priority(),
                            c.status(), c.userName(), c.assignedOfficer(),
                            c.createdAt() == null ? "" : c.createdAt().format(STAMP),
                            c.updatedAt() == null ? "" : c.updatedAt().format(STAMP));
                }
            }
            case "area" -> counts(csv, "Area", analytics.areas(10000));
            case "category" -> counts(csv, "Category", analytics.categories());
            case "priority" -> counts(csv, "Priority", analytics.priorities());
            default -> throw ApiException.badRequest("Unknown report type.");
        }
        String name = "smartwaste-" + type + "-complaints-" + LocalDate.now() + ".csv";
        // A byte-order mark makes Excel open the file as UTF-8.
        byte[] bytes = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        return new CsvFile(name, bytes);
    }

    private static void counts(StringBuilder csv, String heading, List<LabelCount> rows) {
        csv.append(heading).append(",Complaints\n");
        for (LabelCount r : rows) {
            row(csv, r.label(), String.valueOf(r.count()));
        }
    }

    private static void row(StringBuilder csv, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) csv.append(',');
            csv.append(escape(cells[i]));
        }
        csv.append('\n');
    }

    /** Quotes cells when needed and neutralises spreadsheet formulas (= + - @) typed by users. */
    static String escape(String value) {
        if (value == null) return "";
        String v = value;
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
