package io.contexa.example.connector.github;

import io.contexa.contexacore.autonomous.company.CompanyRecordSet.Ticket;
import io.contexa.example.connector.github.GitHubIssues.Event;
import io.contexa.example.connector.github.GitHubIssues.Issue;
import io.contexa.example.connector.github.GitHubIssues.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.LinkedCaseInsensitiveMap;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns an issue into the ticket record Contexa compares with requests. Only what the issue holds is written: the
 * person is its assignee, the approver is who added the approval label, and the target and the last day are the answers
 * to the issue form. An issue nobody approved is a request and not yet a record, so no ticket is made of it.
 */
class TicketMapper {

    static final String APPROVED = "APPROVED";
    static final String CLOSED = "CLOSED";

    private static final Logger log = LoggerFactory.getLogger(TicketMapper.class);
    private static final String TARGET = "Target";
    private static final String LAST_DAY = "Last day";

    private final GitHubConnectorProperties properties;
    /** GitHub logins differ in letter case only by how they are written. */
    private final Map<String, String> accounts = new LinkedCaseInsensitiveMap<>();

    TicketMapper(GitHubConnectorProperties properties) {
        this.properties = properties;
        this.accounts.putAll(properties.accounts());
    }

    /** One ticket for each assignee who has an account here; an issue without approval or without both answers is none. */
    List<Ticket> tickets(Issue issue, Event approval) {
        String target = answer(issue.body(), TARGET);
        Instant until = end(answer(issue.body(), LAST_DAY));
        if (target == null || until == null) {
            log.warn("Issue {} of {} is not a ticket: it needs the answers \"{}\" and \"{}\" of the issue form",
                    issue.number(), properties.repository(), TARGET, LAST_DAY);
            return List.of();
        }
        if (approval == null || !issue.labeled(properties.approvedLabel())) {
            return List.of();
        }
        String status = issue.open() ? APPROVED : CLOSED;
        String approver = person(approval.actor());
        List<String> people = issue.assignees().stream().map(assignee -> accounts.get(assignee.login()))
                .filter(Objects::nonNull).distinct().toList();
        return people.stream().map(account -> new Ticket("GH-" + issue.number() + (people.size() == 1 ? "" : "-" + account),
                account, properties.kind(), approver, target, issue.title(), List.of(), status, approval.createdAt(), until,
                "github:" + properties.repository(), approval.createdAt())).toList();
    }

    private String person(User user) {
        return user == null ? null : accounts.getOrDefault(user.login(), user.login());
    }

    private static Instant end(String lastDay) {
        try {
            return lastDay == null ? null : LocalDate.parse(lastDay).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** The answer to a question of the issue form, which GitHub writes as a heading and the text below it. */
    private static String answer(String body, String question) {
        Matcher answer = Pattern.compile("(?m)^### " + question + "\\s*\\R+([^#\\s][^\\r\\n]*)")
                .matcher(body == null ? "" : body);
        return answer.find() && !"_No response_".equals(answer.group(1).strip()) ? answer.group(1).strip() : null;
    }
}
