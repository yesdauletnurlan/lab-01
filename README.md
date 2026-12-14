# Product: Jira

We build **Jira**. People track **issues**.

## Core item
**Issue** (IssueId, IssueStatus, Rule)

Two rules implement the `Rule` interface:
- `TransitionRule` — checks the status table.
- `AssigneeRequiredRule` — stop-factor: cannot start work without an assignee.

## Status table
| From | To | Allowed? | Business Reason |
| :--- | :--- | :--- | :--- |
| TODO | IN_PROGRESS | Allowed | A developer starts working on an issue. |
| IN_PROGRESS | DONE | Allowed | The work is complete and verified by QA. |
| DONE | TODO | Forbidden | A closed issue cannot be reopened as TODO — would lose resolution history. |
| TODO | DONE | Forbidden | Cannot mark as DONE without working on it — bypasses the workflow. |

## Forbidden — why
1. **DONE → TODO**: A resolved issue must be reopened through a proper "Reopen" action, not reset to TODO — otherwise we lose resolution audit.
2. **TODO → DONE**: Skipping IN_PROGRESS means no one actually worked on the issue — bypasses code review and QA.

## Architecture

The project follows Clean Architecture — dependencies point inward.
The `domain` package is plain Java and never imports `org.springframework`.

### Package diagram

    dto          client        handler         config
    (JSON later) (HTTP later)  (HTTP week 9)   Application
                                                 @Service
           \            \            /                |
            \            \          /           injects Rule
             \            \        /
                         domain
                  IssueId  IssueStatus  Rule
                  TransitionRule  AssigneeRequiredRule
                         (no Spring)

Arrows point inward. Domain never imports org.springframework.

### Packages

| Package  | Responsibility |
| :--- | :--- |
| `domain` | Pure business logic: `IssueId`, `IssueStatus`, `Rule` + 2 implementations. No Spring. |
| `config` | Spring Boot wiring: `Application`, `IssueService` (`@Service`), `RuleConfig` (`@Bean`). |
| `dto`    | Data Transfer Objects — JSON mapping (later). |
| `client` | Outgoing HTTP clients (later). |
| `handler`| Incoming HTTP handlers / REST controllers (week 9). |

### Flow at runtime

1. Spring Boot starts via `Application` (`@SpringBootApplication`).
2. `RuleConfig` registers two `Rule` beans: `TransitionRule`, `AssigneeRequiredRule`.
3. Spring injects `List<Rule>` into `IssueService` (`@Service`).
4. `IssueService.move(from, to)` runs every rule in order.
5. Any failing rule throws `IllegalStateException`.

## Database

- PostgreSQL with table `issue`.
- `id` is a UUID primary key (generated in Java).
- `business_key` is a human-readable number, UNIQUE and NOT NULL.
- `status` has a CHECK constraint for ('TODO', 'IN_PROGRESS', 'DONE').
- JDBC repository (`IssueJdbc`) uses `JdbcTemplate` and `?` placeholders.
- Duplicate business keys throw `DuplicateIssue` (unchecked) and roll back the transaction.
## Security Rules

| Action | Junior | Senior | No token |
|---|---|---|---|
| POST /api/v1/auth/login | anyone | anyone | allowed |
| Create and read issue | yes | yes | 401 |
| Locked status change (close) | 403 | yes | 401 |
| GET /api/me | yes | yes | 401 |
| GET /actuator/health | anyone | anyone | allowed |
| springdoc UI and /v3/api-docs/** | anyone | anyone | allowed |
| Anything else | 403 | 403 | 401 |

## Downstream

- URL: `POST {app.downstream.base-url}/check`
- Required: yes (before status change)
- Timeout → 503 DOWNSTREAM, row unchanged
- 4xx → 422 DOWNSTREAM_REJECTED, row unchanged

## Docker

\`\`\`bash
docker build -t jira:local .
docker run --rm -p 8080:8080 \
-e SPRING_PROFILES_ACTIVE=prod \
-e CSS_DB_URL=jdbc:postgresql://host.docker.internal:5432/css \
-e CSS_DB_USER=css \
-e CSS_DB_PASSWORD=css \
-e CSS_JWT_SECRET="my-super-secret-key-for-lab5-32chars!!" \
-e APP_DOWNSTREAM_BASEURL=http://host.docker.internal:9090 \
jira:local
\`\`\`

Health: http://localhost:8080/actuator/health → 200

## CI

GitHub Actions verify run: (вставь ссылку после первого зелёного запуска)

## Public URLs

- **API:** https://lab-01-wi32.onrender.com
- **Health:** https://lab-01-wi32.onrender.com/actuator/health
- **Swagger:** https://lab-01-wi32.onrender.com/swagger-ui.html
- **Database created:** 2026-12-14
- ## Jira Board
- https://narxoz-team-r34foxec.atlassian.net/jira/software/projects/DE/boards/1