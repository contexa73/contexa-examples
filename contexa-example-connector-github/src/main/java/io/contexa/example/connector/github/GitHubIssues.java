package io.contexa.example.connector.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/** The part of GitHub's REST API the connector needs. */
class GitHubIssues {

    private static final int PAGE = 100;

    @JsonIgnoreProperties(ignoreUnknown = true)
    record User(String login) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Label(String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Issue(int number, String title, String body, String state, List<User> assignees, List<Label> labels,
                 @JsonProperty("pull_request") Map<String, Object> pullRequest) {

        boolean open() {
            return "open".equals(state);
        }

        boolean labeled(String name) {
            return labels.stream().anyMatch(label -> name.equals(label.name()));
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Event(String event, User actor, Label label, @JsonProperty("created_at") Instant createdAt) {

        boolean added(String name) {
            return "labeled".equals(event) && label != null && name.equals(label.name());
        }
    }

    private final RestClient http;
    private final String repository;

    GitHubIssues(RestClient.Builder http, GitHubConnectorProperties properties) {
        if (!properties.repository().matches("[\\w.-]+/[\\w.-]+")) {
            throw new IllegalArgumentException("contexa.connector.github.repository must be owner/name");
        }
        this.repository = "/repos/" + properties.repository();
        this.http = http.baseUrl(properties.apiUrl()).defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeaders(headers -> {
                    if (StringUtils.hasText(properties.token())) {
                        headers.setBearerAuth(properties.token());
                    }
                }).build();
    }

    /** Every issue with the label, open or closed. GitHub lists pull requests as issues too; they are left out. */
    List<Issue> labeled(String label) {
        return all(page -> http.get().uri(repository + "/issues?state=all&labels={label}&per_page={size}&page={page}",
                label, PAGE, page).retrieve().body(new ParameterizedTypeReference<List<Issue>>() {
        })).stream().filter(issue -> issue.pullRequest() == null).toList();
    }

    /** The latest time the label was added to the issue, and by whom; null when it never was. */
    Event labelAdded(int number, String label) {
        return all(page -> http.get().uri(repository + "/issues/{number}/events?per_page={size}&page={page}",
                number, PAGE, page).retrieve().body(new ParameterizedTypeReference<List<Event>>() {
        })).stream().filter(event -> event.added(label)).reduce((earlier, later) -> later).orElse(null);
    }

    void comment(int number, String text) {
        http.post().uri(repository + "/issues/{number}/comments", number).body(Map.of("body", text)).retrieve()
                .toBodilessEntity();
    }

    private static <T> List<T> all(IntFunction<List<T>> pages) {
        List<T> found = new ArrayList<>();
        for (int page = 1; ; page++) {
            List<T> next = pages.apply(page);
            found.addAll(next);
            if (next.size() < PAGE) {
                return found;
            }
        }
    }
}
