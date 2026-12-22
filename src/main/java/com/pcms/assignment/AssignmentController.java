package com.pcms.assignment;

import com.pcms.common.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<AssignmentResponse>> createAssignment(
            @Valid @RequestBody CreateAssignmentRequest request
    ) {
        AssignmentResponse created = assignmentService.createAssignment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Staff assigned to admission successfully", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<List<AssignmentResponse>>> getAssignments(
            @RequestParam(required = false) String patientId,
            @RequestParam(required = false) String visitId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) AssignmentStatus status
    ) {
        List<AssignmentResponse> assignments = assignmentService.getAssignments(patientId, visitId, userId, status);
        return ResponseEntity.ok(ApiResponse.ok("Assignments retrieved", assignments));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<AssignmentResponse>> deactivateAssignment(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Assignment deactivated", assignmentService.deactivateAssignment(id)));
    }
}
