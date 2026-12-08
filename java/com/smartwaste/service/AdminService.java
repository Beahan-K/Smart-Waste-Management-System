package com.smartwaste.service;

import com.smartwaste.dto.ActionEntry;
import com.smartwaste.dto.AdminComplaintView;
import com.smartwaste.dto.AiAnalysis;
import com.smartwaste.dto.ComplaintDetail;
import com.smartwaste.dto.ComplaintFilter;
import com.smartwaste.dto.ComplaintSummary;
import com.smartwaste.dto.OfficerRequest;
import com.smartwaste.dto.OfficerView;
import com.smartwaste.dto.PageResult;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.exception.ApiException;
import com.smartwaste.model.Admin;
import com.smartwaste.model.Priority;
import com.smartwaste.model.Status;
import com.smartwaste.model.WasteCategory;
import com.smartwaste.repository.ActionRepository;
import com.smartwaste.repository.AdminRepository;
import com.smartwaste.repository.AnalysisRepository;
import com.smartwaste.repository.ComplaintRepository;
import com.smartwaste.repository.HistoryRepository;
import com.smartwaste.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Staff-side complaint management. Every change is written to the status history (for status changes)
 * and to the admin_actions audit log, and the citizen is notified.
 */
@Service
public class AdminService {
    private static final Logger log = LoggerFactory.getLogger(AdminService.class);
    private static final DateTimeFormatter NOTE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private final ComplaintRepository complaints;
    private final AnalysisRepository analyses;
    private final HistoryRepository history;
    private final ActionRepository actions;
    private final NotificationRepository notifications;
    private final AdminRepository admins;
    private final AIService ai;
    private final PasswordEncoder encoder;

    public AdminService(ComplaintRepository complaints, AnalysisRepository analyses, HistoryRepository history,
                        ActionRepository actions, NotificationRepository notifications, AdminRepository admins,
                        AIService ai, PasswordEncoder encoder) {
        this.complaints = complaints;
        this.analyses = analyses;
        this.history = history;
        this.actions = actions;
        this.notifications = notifications;
        this.admins = admins;
        this.ai = ai;
        this.encoder = encoder;
    }

    // ------------------------------------------------------------------ read

    public PageResult<ComplaintSummary> list(String search, String status, String priority, String category,
                                             String area, String sort, String order, int page, int size) {
        return complaints.search(new ComplaintFilter(null, search, upper(status), upper(priority), upper(category),
                blankToNull(area), sort, order, page, size));
    }

    public AdminComplaintView view(long id) {
        ComplaintDetail detail = fullDetail(id);
        List<ActionEntry> trail = actions.listByComplaint(id);
        return new AdminComplaintView(detail, trail);
    }

    // ------------------------------------------------------------------ changes

    @Transactional
    public AdminComplaintView changeStatus(SessionUser staff, long id, String statusText, String remarks) {
        Status target = Status.parse(statusText);
        if (target == null) {
            throw ApiException.badRequest("Choose a valid status.");
        }
        ComplaintDetail d = load(id);
        Status current = Status.parse(d.status());
        String note = limit(remarks, 500, "Notes can be at most 500 characters.");

        if (current.isFinal()) {
            throw ApiException.conflict("This complaint is closed, so its status can no longer be changed.");
        }
        if (target == current) {
            throw ApiException.badRequest("The complaint already has this status.");
        }
        if (target == Status.SUBMITTED) {
            throw ApiException.badRequest("A complaint cannot be moved back to Submitted.");
        }
        if ((target == Status.ASSIGNED || target == Status.IN_PROGRESS) && d.assignedAdminId() == null) {
            throw ApiException.badRequest("Assign an officer before setting this status.");
        }
        if (target.isFinal() && note.isEmpty()) {
            throw ApiException.badRequest("Add resolution notes before closing the complaint.");
        }
        applyStatus(staff, d, current, target, note, d.assignedOfficer());
        return view(id);
    }

    @Transactional
    public AdminComplaintView resolve(SessionUser staff, long id, String notes) {
        return changeStatus(staff, id, Status.RESOLVED.name(), notes);
    }

    @Transactional
    public AdminComplaintView assign(SessionUser staff, long id, Long adminId, String remarks) {
        if (adminId == null) {
            throw ApiException.badRequest("Choose an officer to assign.");
        }
        Admin officer = admins.findById(adminId).orElseThrow(() -> ApiException.notFound("Officer not found."));
        ComplaintDetail d = load(id);
        Status current = Status.parse(d.status());
        if (current.isFinal()) {
            throw ApiException.conflict("This complaint is closed and can no longer be assigned.");
        }
        String note = limit(remarks, 300, "Remarks can be at most 300 characters.");
        LocalDateTime now = LocalDateTime.now();

        complaints.assign(id, officer.id(), now);
        actions.add(staff.id(), id, "ASSIGN",
                "Assigned to " + officer.name() + (note.isEmpty() ? "" : ": " + note), now);
        log.info("Admin action: complaint {} assigned to adminId={}", d.complaintCode(), officer.id());

        if (current == Status.SUBMITTED || current == Status.UNDER_REVIEW) {
            applyStatus(staff, d, current, Status.ASSIGNED, "Assigned to " + officer.name(), officer.name());
        } else {
            notifications.add(d.userId(), id,
                    "Your complaint " + d.complaintCode() + " is now handled by " + officer.name() + ".", now);
        }
        return view(id);
    }

    @Transactional
    public AdminComplaintView overridePriority(SessionUser staff, long id, String priorityText, String reason) {
        Priority priority = Priority.parse(priorityText);
        if (priority == null) {
            throw ApiException.badRequest("Choose a valid priority.");
        }
        String why = limit(reason, 300, "The reason can be at most 300 characters.");
        if (why.length() < 5) {
            throw ApiException.badRequest("Give a short reason for changing the priority.");
        }
        ComplaintDetail d = load(id);
        if (Status.parse(d.status()).isFinal()) {
            throw ApiException.conflict("This complaint is closed, so its priority can no longer be changed.");
        }
        if (priority.name().equals(d.priority())) {
            throw ApiException.badRequest("The complaint already has this priority.");
        }
        LocalDateTime now = LocalDateTime.now();
        complaints.updatePriority(id, priority.name(), now);
        actions.add(staff.id(), id, "PRIORITY_OVERRIDE",
                "Priority changed from " + d.priority() + " to " + priority.name() + ": " + why, now);
        log.info("Admin action: complaint {} priority {} -> {}", d.complaintCode(), d.priority(), priority.name());
        return view(id);
    }

    @Transactional
    public AdminComplaintView addNote(SessionUser staff, long id, String noteText) {
        String note = limit(noteText, 500, "Notes can be at most 500 characters.");
        if (note.isEmpty()) {
            throw ApiException.badRequest("Write a note first.");
        }
        ComplaintDetail d = load(id);
        LocalDateTime now = LocalDateTime.now();
        complaints.appendNote(id, formatNote(staff, note, now), now);
        actions.add(staff.id(), id, "NOTE", "Added a note: " + note, now);
        return view(id);
    }

    /** Runs the analysis again (advisory only: the complaint's priority is not changed automatically). */
    @Transactional
    public AiAnalysis reanalyze(SessionUser staff, long id) {
        ComplaintDetail d = load(id);
        LocalDateTime now = LocalDateTime.now();
        AiAnalysis result = ai.analyze(d.title(), WasteCategory.parse(d.category()), d.description(), d.location(),
                d.area());
        analyses.replace(id, result, now);
        actions.add(staff.id(), id, "AI_ANALYSIS", "Re-ran the analysis (source: " + result.source() + ")", now);
        return result.withCreatedAt(now);
    }

    // ------------------------------------------------------------------ officers

    public List<OfficerView> officers() {
        return admins.listAll();
    }

    public OfficerView addOfficer(SessionUser staff, OfficerRequest r) {
        if (!staff.isStaffAdmin()) {
            throw ApiException.forbidden("Only an administrator can add staff accounts.");
        }
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (admins.emailExists(email)) {
            throw ApiException.conflict("A staff account with this email already exists.");
        }
        long id = admins.insert(r.name().trim(), email, encoder.encode(r.password()), "OFFICER", LocalDateTime.now());
        log.info("Staff account created by adminId={}", staff.id());
        return new OfficerView(id, r.name().trim(), email, "OFFICER");
    }

    // ------------------------------------------------------------------ helpers

    private void applyStatus(SessionUser staff, ComplaintDetail d, Status current, Status target, String note,
                             String officerName) {
        LocalDateTime now = LocalDateTime.now();
        complaints.updateStatus(d.id(), target.name(), target == Status.RESOLVED ? now : null, now);
        history.add(d.id(), current.name(), target.name(), staff.name() + " (staff)", note.isEmpty() ? null : note, now);
        if (target.isFinal() && !note.isEmpty()) {
            complaints.appendNote(d.id(), formatNote(staff, note, now), now);
        }
        actions.add(staff.id(), d.id(), "STATUS_CHANGE", "Status changed from " + current.label() + " to "
                + target.label() + (note.isEmpty() ? "" : ": " + note), now);
        notifications.add(d.userId(), d.id(), notificationText(d.complaintCode(), target, officerName), now);
        log.info("Admin action: complaint {} status {} -> {}", d.complaintCode(), current, target);
    }

    private static String notificationText(String code, Status status, String officerName) {
        return switch (status) {
            case UNDER_REVIEW -> "Your complaint " + code + " is now under review.";
            case ASSIGNED -> officerName == null
                    ? "Your complaint " + code + " has been assigned."
                    : "Your complaint " + code + " has been assigned to " + officerName + ".";
            case IN_PROGRESS -> "Your complaint " + code + " is now in progress.";
            case RESOLVED -> "Your complaint " + code + " has been resolved.";
            case REJECTED -> "Your complaint " + code + " was rejected. See the resolution notes for details.";
            default -> "The status of your complaint " + code + " changed to " + status.label() + ".";
        };
    }

    private static String formatNote(SessionUser staff, String note, LocalDateTime at) {
        return "[" + at.format(NOTE_TIME) + "] " + staff.name() + ": " + note;
    }

    private ComplaintDetail load(long id) {
        return complaints.findDetailById(id).orElseThrow(() -> ApiException.notFound("Complaint not found."));
    }

    private ComplaintDetail fullDetail(long id) {
        ComplaintDetail d = load(id);
        return d.withExtras(analyses.findByComplaintId(id).orElse(null), history.list(id));
    }

    private static String limit(String text, int max, String message) {
        String t = text == null ? "" : text.trim();
        if (t.length() > max) {
            throw ApiException.badRequest(message);
        }
        return t;
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
