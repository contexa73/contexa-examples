package io.contexa.contexaexampledocuments.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

/** Reads the signed-in account from the session for the requests that carry no security context. */
@Component
public class SignedInAccount {

    private final AccountRepository accounts;

    SignedInAccount(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public Account of(HttpServletRequest request) {
        return find(request).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public Optional<Account> find(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object context = session == null ? null
                : session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        return context instanceof SecurityContext signedIn && signedIn.getAuthentication() != null
                ? accounts.find(signedIn.getAuthentication().getName()) : Optional.empty();
    }
}
