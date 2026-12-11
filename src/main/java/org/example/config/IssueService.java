package org.example.config;

import org.example.client.DownstreamClient;
import org.example.domain.DuplicateIssue;
import org.example.domain.IssueNotFound;
import org.example.domain.IssueStatus;
import org.example.domain.Rule;
import org.example.handler.IssueResponse;
import org.example.persistence.IssueJdbc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class IssueService {

    private final List<Rule> rules;
    private final IssueJdbc issues;
    private final DownstreamClient downstream;

    public IssueService(List<Rule> rules, IssueJdbc issues, DownstreamClient downstream) {
        this.rules = rules;
        this.issues = issues;
        this.downstream = downstream;
    }

    public IssueStatus move(IssueStatus from, IssueStatus to) {
        for (Rule rule : rules) {
            rule.check(from, to);
        }
        return to;
    }

    @Transactional
    public void insertTwice(String key) {
        issues.insert(UUID.randomUUID(), key, "TODO", "Printer dead");
        try {
            issues.insert(UUID.randomUUID(), key, "TODO", "Printer again");
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateIssue(key);
        }
    }

    @Transactional
    public void register(UUID id, String key, String title) {
        try {
            issues.insert(id, key, "TODO", title);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateIssue(key);
        }
    }

    @Transactional
    public IssueResponse close(UUID id, String actor) {
        // 1. Find the issue
        var row = issues.findById(id)
                .orElseThrow(() -> new IssueNotFound(id.toString()));

        // 2. REQUIRED call: check budget before close
        // If this throws DownstreamUnavailable / DownstreamRejected → status NOT changed
        downstream.check(row.businessKey());

        // 3. Update status to DONE
        String newStatus = IssueStatus.DONE.name();
        issues.updateStatus(id, newStatus);

        // 4. Return response
        return new IssueResponse(
                row.id().toString(),
                row.businessKey(),
                newStatus,
                row.title()
        );
    }
}