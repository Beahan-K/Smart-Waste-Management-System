package com.smartwaste.controller;

import com.smartwaste.config.AuthContext;
import com.smartwaste.dto.ComplaintDetail;
import com.smartwaste.dto.ComplaintSummary;
import com.smartwaste.dto.ComplaintUpdateRequest;
import com.smartwaste.dto.CreateComplaintResponse;
import com.smartwaste.dto.PageResult;
import com.smartwaste.dto.SessionUser;
import com.smartwaste.dto.TrackResponse;
import com.smartwaste.dto.UserSummary;
import com.smartwaste.service.ComplaintService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** Citizen endpoints. A citizen can only ever see and change their own complaints. */
@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
    private final ComplaintService complaints;

    public ComplaintController(ComplaintService complaints) {
        this.complaints = complaints;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreateComplaintResponse> create(
            HttpServletRequest request,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "description", required = false) String description,
            @RequestParam(name = "location", required = false) String location,
            @RequestParam(name = "area", required = false) String area,
            @RequestParam(name = "incidentDate", required = false) String incidentDate,
            @RequestParam(name = "additionalDetails", required = false) String additionalDetails,
            @RequestParam(name = "image", required = false) MultipartFile image) {
        SessionUser user = AuthContext.requireUser(request);
        CreateComplaintResponse created = complaints.create(user, title, category, description, location, area,
                incidentDate, additionalDetails, image);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public PageResult<ComplaintSummary> list(
            HttpServletRequest request,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "priority", required = false) String priority,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "order", required = false) String order,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        SessionUser user = AuthContext.requireUser(request);
        return complaints.list(user.id(), search, status, priority, category, sort, order, page, size);
    }

    @GetMapping("/summary")
    public UserSummary summary(HttpServletRequest request) {
        return complaints.summary(AuthContext.requireUser(request).id());
    }

    @GetMapping("/{id:\\d+}")
    public ComplaintDetail get(@PathVariable long id, HttpServletRequest request) {
        return complaints.getOwned(AuthContext.requireUser(request).id(), id);
    }

    @PutMapping("/{id:\\d+}")
    public ComplaintDetail update(@PathVariable long id, @RequestBody ComplaintUpdateRequest body,
                                  HttpServletRequest request) {
        return complaints.update(AuthContext.requireUser(request), id, body);
    }

    @DeleteMapping("/{id:\\d+}")
    public Map<String, String> withdraw(@PathVariable long id, HttpServletRequest request) {
        complaints.withdraw(AuthContext.requireUser(request), id);
        return Map.of("message", "Your complaint has been withdrawn.");
    }

    /** Public: anyone with a complaint ID sees a limited view; the owner and staff see everything. */
    @GetMapping("/track/{code}")
    public TrackResponse track(@PathVariable String code, HttpServletRequest request) {
        return complaints.track(code, AuthContext.get(request));
    }
}
