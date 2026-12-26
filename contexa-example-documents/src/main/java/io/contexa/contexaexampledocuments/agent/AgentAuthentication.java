package io.contexa.contexaexampledocuments.agent;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

/** An agent that works for an employee: the name is the employee's, and the agent is named beside it. */
public class AgentAuthentication extends AbstractAuthenticationToken {

    private final String delegator;
    private final String agentId;

    AgentAuthentication(String delegator, String agentId) {
        super(AuthorityUtils.createAuthorityList("ROLE_" + AgentKeyFilter.ROLE));
        this.delegator = delegator;
        this.agentId = agentId;
        setAuthenticated(true);
    }

    public String getAgentId() {
        return agentId;
    }

    @Override
    public Object getPrincipal() {
        return delegator;
    }

    @Override
    public Object getCredentials() {
        return null;
    }
}
