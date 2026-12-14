package org.example.handler;

import org.example.config.IssueService;
import org.example.domain.DuplicateIssue;
import org.example.domain.IssueNotFound;
import org.example.domain.IssueStatus;
import org.example.persistence.IssueJdbc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/issues")
public class IssueController {

    private final IssueJdbc issues;
    private final IssueService issueService;

    public IssueController(IssueJdbc issues, IssueService issueService) {
        this.issues = issues;
        this.issueService = issueService;
    }

    @PostMapping
    public ResponseEntity<IssueResponse> create(@Valid @RequestBody CreateIssueRequest request) {
        UUID id = UUID.randomUUID();
        try {
            issues.insert(id, request.businessKey(), IssueStatus.TODO.name(), request.title());
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateIssue(request.businessKey());
        }

        IssueResponse response = new IssueResponse(
                id.toString(),
                request.businessKey(),
                IssueStatus.TODO.name(),
                request.title()
        );

        return ResponseEntity
                .created(URI.create("/api/v1/issues/" + id))
                .body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<IssueResponse> get(@PathVariable String id) {
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("id must be a UUID");
        }

        var row = issues.findById(uuid)
                .orElseThrow(() -> new IssueNotFound(id));

        IssueResponse response = new IssueResponse(
                row.id().toString(),
                row.businessKey(),
                row.status(),
                row.title()
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('SENIOR')")
    public ResponseEntity<IssueResponse> closeIssue(
            @PathVariable String id,
            Authentication authentication) {

        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("id must be a UUID");
        }

        // Делегируем в сервис: downstream.check() + updateStatus
        IssueResponse response = issueService.close(uuid, authentication.getName());

        return ResponseEntity.ok(response);
    }
}