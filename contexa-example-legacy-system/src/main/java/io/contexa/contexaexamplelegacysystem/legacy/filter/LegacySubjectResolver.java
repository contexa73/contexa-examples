package io.contexa.contexaexamplelegacysystem.legacy.filter;

import io.contexa.contexaexamplelegacysystem.legacy.model.LegacyUserSession;
import io.contexa.contexacommon.security.bridge.subject.ContexaAuthentication;
import io.contexa.contexacommon.security.bridge.subject.ContexaRequestView;
import io.contexa.contexacommon.security.bridge.subject.ContexaSubject;
import io.contexa.contexacommon.security.bridge.subject.ContexaSubjectResolver;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Tells Contexa the user the legacy login left in the session; empty for a request nobody signed in to.
 * <p>
 * Whichever way a user signs in (the form, the {@code X-Auth-Token} header or the remember-me cookie),
 * {@link LegacyAuthFilter} keeps the user in the session attribute {@link LegacyAuthFilter#SESSION_USER_KEY},
 * so this resolver reads that one value. It only reads the session and never creates one, and Contexa writes
 * nothing into the application's session or SecurityContext. A sign-out removes the attribute, so the resolver
 * answers empty and Contexa's identity is gone from the next request on.
 */
@Component
class LegacySubjectResolver implements ContexaSubjectResolver {

    @Override
    public Optional<ContexaSubject> resolve(ContexaRequestView request) {
        return request.sessionAttribute(LegacyAuthFilter.SESSION_USER_KEY, LegacyUserSession.class)
                .map(LegacySubjectResolver::subjectOf);
    }

    /**
     * The legacy user as Contexa's subject: the user id and the mail address are required, the mail address being
     * where a one-time code goes in a step-up. The roles are handed over as they are, without a prefix.
     */
    static ContexaSubject subjectOf(LegacyUserSession user) {
        return ContexaSubject.of(user.getUserId(), user.getEmail())
                .displayName(user.getDisplayName())
                .authorities(user.getRoles())
                .authentication(ContexaAuthentication.of(user.getAuthMethod()))
                .build();
    }
}
