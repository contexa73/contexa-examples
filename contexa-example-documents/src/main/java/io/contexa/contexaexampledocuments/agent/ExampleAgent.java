package io.contexa.contexaexampledocuments.agent;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An agent that calls this application's API over HTTP with its own key, as an agent on another server would. Its
 * runs are kept so that the screen shows what each request received.
 */
@Component
public class ExampleAgent {

    /**
     * @param delivered the revisions the agent received
     * @param refusal   why the request was refused, or null
     */
    public record Run(int requested, int delivered, int status, Refusal refusal, String control, Instant startedAt,
                      Instant endedAt) {
    }

    /**
     * What Contexa answers an agent it refuses.
     *
     * @param error          {@code AGENT_CONFIRMATION_REQUIRED}, {@code AGENT_SCOPE_NARROWED} and so on
     * @param confirmationId the confirmation the employee is asked for, or null
     * @param until          when the narrowed scope ends, or null
     */
    public record Refusal(String error, String confirmationId, Instant until) {

        static Refusal of(JsonNode body) {
            String until = body.path("until").asString(null);
            return new Refusal(body.path("error").asString(null), body.path("confirmationId").asString(null),
                    until == null ? null : Instant.parse(until));
        }
    }

    private static final String PROJECT = "HX-310";
    private static final int KEPT = 50;

    private final AgentKey key;
    private final Environment environment;
    private final JsonMapper json;
    private final RestClient client = RestClient.builder().requestFactory(patient()).build();
    private final Map<String, Deque<Run>> runs = new ConcurrentHashMap<>();

    ExampleAgent(AgentKey key, Environment environment, JsonMapper json) {
        this.key = key;
        this.environment = environment;
        this.json = json;
    }

    public Run run(String delegator, int items, String control) {
        Instant startedAt = Instant.now();
        Run run = client.get()
                .uri("http://localhost:{port}/agent-api/drawings?project={project}&items={items}",
                        environment.getProperty("local.server.port"), PROJECT, items)
                .headers(headers -> {
                    headers.setBearerAuth(key.value());
                    headers.set(AgentKeyFilter.DELEGATOR_HEADER, delegator);
                    headers.set(HttpHeaders.ACCEPT, "application/json");
                    headers.set(HttpHeaders.USER_AGENT, "doc-agent/1.0");
                })
                .exchange((request, response) -> {
                    JsonNode body = read(new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8));
                    boolean delivered = response.getStatusCode().is2xxSuccessful() && body != null && body.isArray();
                    return new Run(items, delivered ? body.size() : 0, response.getStatusCode().value(),
                            delivered || body == null ? null : Refusal.of(body), control, startedAt, Instant.now());
                });
        Deque<Run> own = runs.computeIfAbsent(delegator, id -> new ArrayDeque<>());
        synchronized (own) {
            own.addFirst(run);
            if (own.size() > KEPT) {
                own.removeLast();
            }
        }
        return run;
    }

    public List<Run> runs(String delegator) {
        Deque<Run> own = runs.get(delegator);
        if (own == null) {
            return List.of();
        }
        synchronized (own) {
            return List.copyOf(own);
        }
    }

    public String id() {
        return AgentKeyFilter.AGENT_ID;
    }

    /** The answer comes after the decision, which a local model takes 10 to 40 seconds for. */
    private static JdkClientHttpRequestFactory patient() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMinutes(3));
        return factory;
    }

    private JsonNode read(String body) {
        try {
            return body.isBlank() ? null : json.readTree(body);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
