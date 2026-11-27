package io.contexa.contexaexamplelegacysystem;

import io.contexa.contexacommon.annotation.EnableAISecurity;
import io.contexa.contexacommon.security.bridge.SecurityMode;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Legacy system with Contexa AI Zero Trust protection.
 * <p>
 * SANDBOX mode: the application keeps its sign-in. Contexa builds no sign-in chain for the application and adds only
 * the flow of its own administrators under /contexa/admin. The authentication ownership is not set, so it follows the
 * mode (HOST_OWNED).
 * The application signs its users in without Spring Security and declares no security chain: with neither a chain nor
 * Spring Security users, Contexa puts an isolation chain without filters in place that lets every request through, and
 * the legacy access rules stay with LegacyAuthFilter and LegacyAuthorizationInterceptor.
 * LegacySubjectResolver tells Contexa the user the legacy login left in the session; Contexa calls it once a request,
 * after every filter of the application, and decides the @Protectable calls for that user. Contexa writes nothing into
 * the application's session or SecurityContext.
 */
@EnableAISecurity(
        mode = SecurityMode.SANDBOX
)
@SpringBootApplication
public class ContexaExampleLegacySystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContexaExampleLegacySystemApplication.class, args);
    }
}
