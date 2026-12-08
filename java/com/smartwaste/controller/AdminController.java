package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.dto.AdminComplaintView;
import com.smartwaste.dto.AssignRequest;
import com.smartwaste.dto.ComplaintSummary;
import com.smartwaste.dto.Dashboard;
import com.smartwaste.dto.NoteRequest;
import com.smartwaste.dto.OfficerRequest;
import com.smartwaste.dto.OfficerView;
import com.smartwaste.dto.PageResult;
import com.smartwaste.dto.PriorityRequest;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.dto.StatusUpdateRequest;
import com.smartwaste.service.AdminService;
import com.smartwaste.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Staff endpoints. The interceptor already blocks non-staff; requireStaff() is a second safety check. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;
    private final AnalyticsService analytics;

    public AdminController(AdminService admin, AnalyticsService analytics) {
        this.admin = admin;
        this.analytics = analytics;
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard(HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return analytics.dashboard();
    }

    @GetMapping("/complaints")
    public PageResult<ComplaintSummary> list(
            HttpServletRequest request,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "priority", required = false) String priority,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "area", required = false) String area,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "order", required = false) String order,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        AuthContext.requireStaff(request);
        return admin.list(search, status, priority, category, area, sort, order, page, size);
    }

    @GetMapping("/complaints/{id:\\d+}")
    public AdminComplaintView view(@PathVariable long id, HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return admin.view(id);
    }

    @PutMapping("/complaints/{id:\\d+}/status")
    public AdminComplaintView status(@PathVariable long id, @RequestBody StatusUpdateRequest body,
                                     HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return admin.changeStatus(staff, id, body.status(), body.remarks());
    }

    @PutMapping("/complaints/{id:\\d+}/assign")
    public AdminComplaintView assign(@PathVariable long id, @RequestBody AssignRequest body,
                                     HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return admin.assign(staff, id, body.adminId(), body.remarks());
    }

    @PutMapping("/complaints/{id:\\d+}/priority")
    public AdminComplaintView priority(@PathVariable long id, @RequestBody PriorityRequest body,
                                       HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return admin.overridePriority(staff, id, body.priority(), body.reason());
    }

    @PostMapping("/complaints/{id:\\d+}/notes")
    public AdminComplaintView note(@PathVariable long id, @RequestBody NoteRequest body, HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return admin.addNote(staff, id, body.note());
    }

    @PostMapping("/complaints/{id:\\d+}/resolve")
    public AdminComplaintView resolve(@PathVariable long id, @RequestBody NoteRequest body,
                                      HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return admin.resolve(staff, id, body.note());
    }

    @GetMapping("/officers")
    public List<OfficerView> officers(HttpServletRequest request) {
        AuthContext.requireStaff(request);
        return admin.officers();
    }

    @PostMapping("/officers")
    public ResponseEntity<OfficerView> addOfficer(@Valid @RequestBody OfficerRequest body,
                                                  HttpServletRequest request) {
        SessionUser staff = AuthContext.requireStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(admin.addOfficer(staff, body));
    }
}
