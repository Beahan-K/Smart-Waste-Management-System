package com.smartwaste.service;

import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.dto.ComplaintDetail;
import com.smartwaste.dto.ComplaintFilter;
import com.smartwaste.dto.ComplaintSummary;
import com.smartwaste.dto.ComplaintUpdateRequest;
import com.smartwaste.dto.CreateComplaintResponse;
import com.smartwaste.dto.LabelCount;
import com.smartwaste.dto.PageResult;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.dto.StatusEntry;
import com.smartwaste.dto.TrackResponse;
import com.smartwaste.dto.UserSummary;
import com.smartwaste.exception.ApiException;
import com.smartwaste.model.WasteCategory;
import com.smartwaste.repository.AnalysisRepository;
import com.smartwaste.repository.ComplaintRepository;
import com.smartwaste.repository.HistoryRepository;
import com.smartwaste.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Citizen-side complaint logic: submit (with image + AI analysis), list, view, edit, withdraw, track. */
@Service
public class ComplaintService {
    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);
    private static final Pattern CODE_PATTERN = Pattern.compile("^SWM-\\d{4}-\\d{5,}$");

    private final ComplaintRepository complaints;
    private final AnalysisRepository analyses;
    private final HistoryRepository history;
    private final NotificationRepository notifications;
    private final FileStorageService storage;
    private final AIService ai;
    private final TransactionTemplate tx;

    public ComplaintService(ComplaintRepository complaints, AnalysisRepository analyses, HistoryRepository history,
                            NotificationRepository notifications, FileStorageService storage, AIService ai,
                            TransactionTemplate tx) {
        this.complaints = complaints;
        this.analyses = analyses;
        this.history = history;
        this.notifications = notifications;
        this.storage = storage;
        this.ai = ai;
        this.tx = tx;
    }

    // ------------------------------------------------------------------ create

    public CreateComplaintResponse create(SessionUser user, String titleIn, String categoryIn, String descriptionIn,
                                          String locationIn, String areaIn, String dateIn, String extraIn,
                                          MultipartFile image) {
        final String title = clean(titleIn);
        final String description = clean(descriptionIn);
        final String location = clean(locationIn);
        final String area = clean(areaIn);
        final String extra = clean(extraIn);
        final WasteCategory category = WasteCategory.parse(categoryIn);
        final LocalDate incidentDate = parseDate(dateIn);

        Map<String, String> errors = new LinkedHashMap<>();
        if (title.length() < 5 || title.length() > 150) errors.put("title", "Enter a title of 5 to 150 characters.");
        if (category == null) errors.put("category", "Choose a waste category.");
        if (description.length() < 20 || description.length() > 2000) {
            errors.put("description", "Describe the problem in 20 to 2000 characters.");
        }
        if (location.length() < 5 || location.length() > 255) {
            errors.put("location", "Enter the street or landmark (5 to 255 characters).");
        }
        if (area.length() < 2 || area.length() > 100) errors.put("area", "Enter the area or locality.");
        if (incidentDate == null || incidentDate.isAfter(LocalDate.now())) {
            errors.put("incidentDate", "Enter a valid date that is not in the future.");
        }
        if (extra.length() > 1000) errors.put("additionalDetails", "Additional details can be at most 1000 characters.");
        if (!errors.isEmpty()) {
            throw new ApiException(400, "Please correct the highlighted fields.", errors);
        }

        final String imageUrl = storage.store(image);          // validates type, size and content
        final AiAnalysis analysis = ai.analyze(title, category, description, location, area);

        try {
            return tx.execute(status -> {
                LocalDateTime now = LocalDateTime.now();
                long id = complaints.insert(user.id(), title, description, category.name(), location, area,
                        incidentDate, extra.isEmpty() ? null : extra, imageUrl, analysis.aiPriority(), now);
                String code = String.format("SWM-%d-%05d", now.getYear(), id);
                complaints.setCode(id, code);
                analyses.replace(id, analysis, now);
                history.add(id, null, "SUBMITTED", user.name(), "Complaint submitted", now);
                notifications.add(user.id(), id, "Your complaint " + code + " has been received.", now);
                log.info("Complaint {} submitted (analysis source: {})", code, analysis.source());
                return new CreateComplaintResponse(id, code, analysis.withCreatedAt(now));
            });
        } catch (RuntimeException e) {
            storage.delete(imageUrl);
            throw e;
        }
    }

    // ------------------------------------------------------------------ read

    public UserSummary summary(long userId) {
        long total = 0, pending = 0, inProgress = 0, resolved = 0;
        for (LabelCount row : complaints.statusCountsForUser(userId)) {
            total += row.count();
            switch (row.label()) {
                case "SUBMITTED", "UNDER_REVIEW" -> pending += row.count();
                case "ASSIGNED", "IN_PROGRESS" -> inProgress += row.count();
                case "RESOLVED" -> resolved += row.count();
                default -> { }
            }
        }
        return new UserSummary(total, pending, inProgress, resolved);
    }

    public PageResult<ComplaintSummary> list(long userId, String search, String status, String priority,
                                             String category, String sort, String order, int page, int size) {
        return complaints.search(new ComplaintFilter(userId, search, upper(status), upper(priority), upper(category),
                null, sort, order, page, size));
    }

    public ComplaintDetail getOwned(long userId, long id) {
        ComplaintDetail detail = complaints.findDetailById(id)
                .filter(d -> d.userId() == userId)
                .orElseThrow(() -> ApiException.notFound("Complaint not found."));
        return withExtras(detail);
    }

    /**
     * Tracking by complaint ID. Anyone may look up a complaint ID and see a limited view (no description,
     * street address, contact details or staff notes). The owner and staff also get the full detail.
     */
    public TrackResponse track(String codeInput, SessionUser viewer) {
        String code = codeInput == null ? "" : codeInput.trim().toUpperCase(Locale.ROOT);
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw ApiException.badRequest("Enter a complaint ID like SWM-2026-00001.");
        }
        ComplaintDetail d = complaints.findDetailByCode(code)
                .orElseThrow(() -> ApiException.notFound("Complaint not found. Check the ID and try again."));
        List<StatusEntry> entries = history.list(d.id());
        boolean full = viewer != null && (viewer.isStaff() || viewer.id() == d.userId());

        List<StatusEntry> timeline = new ArrayList<>();
        for (StatusEntry e : entries) {
            timeline.add(full ? e : new StatusEntry(e.oldStatus(), e.newStatus(), null, null, e.createdAt()));
        }
        ComplaintDetail detail = full ? d.withExtras(analyses.findByComplaintId(d.id()).orElse(null), entries) : null;
        return new TrackResponse(d.complaintCode(), d.category(), d.area(), d.priority(), d.status(),
                d.assignedOfficer(), d.createdAt(), d.updatedAt(), timeline, full, detail);
    }

    // ------------------------------------------------------------------ edit / withdraw

    public ComplaintDetail update(SessionUser user, long id, ComplaintUpdateRequest r) {
        ComplaintDetail d = getOwned(user.id(), id);
        requireSubmitted(d, "edited");

        String title = clean(r.title());
        String description = clean(r.description());
        String location = clean(r.location());
        String area = clean(r.area());
        String extra = clean(r.additionalDetails());

        Map<String, String> errors = new LinkedHashMap<>();
        if (title.length() < 5 || title.length() > 150) errors.put("title", "Enter a title of 5 to 150 characters.");
        if (description.length() < 20 || description.length() > 2000) {
            errors.put("description", "Describe the problem in 20 to 2000 characters.");
        }
        if (location.length() < 5 || location.length() > 255) {
            errors.put("location", "Enter the street or landmark (5 to 255 characters).");
        }
        if (area.length() < 2 || area.length() > 100) errors.put("area", "Enter the area or locality.");
        if (extra.length() > 1000) errors.put("additionalDetails", "Additional details can be at most 1000 characters.");
        if (!errors.isEmpty()) {
            throw new ApiException(400, "Please correct the highlighted fields.", errors);
        }

        AiAnalysis fresh = ai.analyze(title, WasteCategory.parse(d.category()), description, location, area);
        AiAnalysis previous = d.analysis();
        LocalDateTime now = LocalDateTime.now();
        tx.executeWithoutResult(status -> {
            complaints.updateEditable(id, title, description, location, area, extra.isEmpty() ? null : extra, now);
            analyses.replace(id, fresh, now);
            // Only move the priority if staff have not overridden the earlier AI suggestion.
            if (previous != null && d.priority().equals(previous.aiPriority())) {
                complaints.updatePriority(id, fresh.aiPriority(), now);
            }
        });
        return getOwned(user.id(), id);
    }

    public void withdraw(SessionUser user, long id) {
        ComplaintDetail d = getOwned(user.id(), id);
        requireSubmitted(d, "withdrawn");
        complaints.delete(id);
        storage.delete(d.imageUrl());
        log.info("Complaint {} withdrawn by its owner", d.complaintCode());
    }

    // ------------------------------------------------------------------ helpers

    private void requireSubmitted(ComplaintDetail d, String verb) {
        if (!"SUBMITTED".equals(d.status())) {
            throw ApiException.conflict("This complaint is already being handled and can no longer be " + verb + ".");
        }
    }

    private ComplaintDetail withExtras(ComplaintDetail d) {
        return d.withExtras(analyses.findByComplaintId(d.id()).orElse(null), history.list(d.id()));
    }

    static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private static LocalDate parseDate(String s) {
        try {
            return s == null || s.isBlank() ? null : LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
