package org.example.handler;

import org.example.domain.IssueNotFound;
import org.example.domain.IssueStatus;
import org.example.persistence.IssueJdbc;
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

    public IssueController(IssueJdbc issues) {
        this.issues = issues;
    }

    @PostMapping
    public ResponseEntity<IssueResponse> create(@Valid @RequestBody CreateIssueRequest request) {
        UUID id = UUID.randomUUID();
        issues.insert(id, request.businessKey(), IssueStatus.TODO.name(), request.title());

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

    // 🔒 ЗАБЛОКИРОВАННОЕ ДЕЙСТВИЕ (доступно только SENIOR)
    // Замени "close" на свой глагол из Лабы 1 (например, "approve", "complete")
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

        // Находим текущую задачу
        var row = issues.findById(uuid)
                .orElseThrow(() -> new IssueNotFound(id));

        // Проверяем бизнес-правило: можно ли перейти в DONE (из Лабы 1/2)
        // Здесь мы просто меняем статус, но в реальности надо вызвать policy
        String newStatus = IssueStatus.DONE.name();

        // Обновляем в БД (нужно добавить метод updateStatus в IssueJdbc, см. ниже)
        issues.updateStatus(uuid, newStatus);

        // Кто сделал действие (из токена, не из JSON)
        String actor = authentication.getName();
        System.out.println("Actor " + actor + " closed issue " + id); // Логируем (без токена)

        IssueResponse response = new IssueResponse(
                row.id().toString(),
                row.businessKey(),
                newStatus,
                row.title()
        );

        return ResponseEntity.ok(response);
    }
}