package io.contexa.contexaexampledocuments.agent;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ExampleAgentTest {

    private final JsonMapper json = new JsonMapper();

    @Test
    void refusalNamesTheConfirmationTheEmployeeIsAskedFor() {
        assertThat(ExampleAgent.Refusal.of(json.readTree("""
                {"error":"AGENT_CONFIRMATION_REQUIRED","confirmationId":"c-1","status":"PENDING"}""")))
                .isEqualTo(new ExampleAgent.Refusal("AGENT_CONFIRMATION_REQUIRED", "c-1", null));
    }

    @Test
    void refusalNamesWhenTheNarrowedScopeEnds() {
        assertThat(ExampleAgent.Refusal.of(json.readTree("""
                {"error":"AGENT_SCOPE_NARROWED","allowed":["READ"],"until":"2026-12-27T01:00:00Z"}""")))
                .isEqualTo(new ExampleAgent.Refusal("AGENT_SCOPE_NARROWED", null, Instant.parse("2026-12-27T01:00:00Z")));
    }

    @Test
    void refusalWithoutDetailsIsStillARefusal() {
        assertThat(ExampleAgent.Refusal.of(json.readTree("[]"))).isEqualTo(new ExampleAgent.Refusal(null, null, null));
    }
}
