package io.contexa.contexaexampledocuments.history;

import io.contexa.contexacommon.enums.ZeroTrustAction;
import io.contexa.contexacore.autonomous.repository.ZeroTrustActionRepository;
import io.contexa.contexacore.autonomous.utils.SessionFingerprintUtil;
import io.contexa.contexaexampledocuments.history.DecisionStates.Change;
import io.contexa.contexaexampledocuments.history.DecisionStates.ChangeMark;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DecisionStatesTest {

    private static final String ENGINEER = "engineer";

    private final Map<String, ZeroTrustAction> inForce = new HashMap<>();
    private final DecisionStates states = new DecisionStates(decisions());
    private final MockHttpSession session = new MockHttpSession(null, "first");
    private final Device office = new Device(session, "Chrome/Windows");
    private final Device other = new Device(new MockHttpSession(null, "second"), "Chrome/Windows");
    private final Device copied = new Device(session, "Chrome/Linux");

    @Test
    void twoSessionsWithDifferentDecisionsAreNoChange() {
        for (int second = 0; second < 5; second++) {
            look(office, ZeroTrustAction.ALLOW);
            look(other, ZeroTrustAction.CHALLENGE);
        }
        assertThat(states.changes(ENGINEER)).isEmpty();
    }

    @Test
    void aCompletedStepUpIsNotedOnceWhileAnotherDeviceOfTheSessionStaysChallenged() {
        look(office, ZeroTrustAction.CHALLENGE);
        look(copied, ZeroTrustAction.CHALLENGE);
        for (int second = 0; second < 5; second++) {
            look(office, ZeroTrustAction.ALLOW);
            look(copied, ZeroTrustAction.CHALLENGE);
        }
        assertThat(states.changes(ENGINEER)).extracting(ChangeMark::type).containsExactly(Change.VERIFIED);
    }

    @Test
    void aCompletedStepUpIsNotedOnceWhileAnotherSessionStaysChallenged() {
        look(office, ZeroTrustAction.CHALLENGE);
        look(other, ZeroTrustAction.CHALLENGE);
        for (int second = 0; second < 5; second++) {
            look(office, ZeroTrustAction.ALLOW);
            look(other, ZeroTrustAction.CHALLENGE);
        }
        assertThat(states.changes(ENGINEER)).extracting(ChangeMark::type).containsExactly(Change.VERIFIED);
    }

    @Test
    void aReleaseIsNotedOnceForTheAccount() {
        look(office, ZeroTrustAction.BLOCK);
        look(other, ZeroTrustAction.BLOCK);
        for (int second = 0; second < 5; second++) {
            look(office, ZeroTrustAction.PENDING_ANALYSIS);
            look(other, ZeroTrustAction.PENDING_ANALYSIS);
        }
        assertThat(states.changes(ENGINEER)).extracting(ChangeMark::type).containsExactly(Change.RELEASED);
    }

    /** The screen of a device asks for the state while this decision is in force there. */
    private void look(Device device, ZeroTrustAction decision) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(device.session());
        request.setRequestedSessionId(device.session().getId());
        request.addHeader("User-Agent", device.browser());
        inForce.put(SessionFingerprintUtil.generateContextBindingHash(request), decision);
        assertThat(states.of(ENGINEER, request)).isEqualTo(decision);
    }

    private record Device(MockHttpSession session, String browser) {
    }

    private ZeroTrustActionRepository decisions() {
        ZeroTrustActionRepository repository = mock(ZeroTrustActionRepository.class);
        when(repository.getCurrentAction(anyString(), any())).thenAnswer(call -> inForce.get(call.<String>getArgument(1)));
        return repository;
    }
}
