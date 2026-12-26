package io.contexa.contexaexampledocuments.account;

import io.contexa.contexacommon.security.bridge.subject.ContexaDelegation;
import io.contexa.contexacommon.security.bridge.subject.ContexaSubject;
import io.contexa.contexacommon.security.bridge.subject.ContexaSubjectMapper;
import io.contexa.contexaexampledocuments.agent.AgentAuthentication;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Tells Contexa who sends a request: the account that signed in, or the agent that works for an account. The mail
 * address is where Contexa sends the one-time code of a step-up. The scope of the agent's work is not repeated here:
 * the employee records it through Contexa's delegation API, and Contexa looks it up by the agent's id.
 */
@Component
class AccountSubjectMapper implements ContexaSubjectMapper {

    private final AccountRepository accounts;

    AccountSubjectMapper(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public Optional<ContexaSubject> map(Authentication authentication) {
        return accounts.find(authentication.getName()).map(account -> {
            ContexaSubject.Builder subject = ContexaSubject.of(account.id(), account.email())
                    .displayName(account.displayName())
                    .authorities(authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
            if (authentication instanceof AgentAuthentication agent) {
                subject.delegation(ContexaDelegation.of(agent.getAgentId()).build());
            }
            return subject.build();
        });
    }
}
