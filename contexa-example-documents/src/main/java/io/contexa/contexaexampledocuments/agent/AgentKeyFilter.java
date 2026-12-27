package io.contexa.contexaexampledocuments.agent;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Signs the agent in by its key. The employee it works for comes in a header the agent platform sets. */
public class AgentKeyFilter extends OncePerRequestFilter {

    public static final String ROLE = "AGENT";
    static final String AGENT_ID = "doc-agent";
    static final String DELEGATOR_HEADER = "X-Delegated-By";
    private static final String BEARER = "Bearer ";

    private final AgentKey key;

    public AgentKeyFilter(AgentKey key) {
        this.key = key;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        String delegator = request.getHeader(DELEGATOR_HEADER);
        if (authorization != null && authorization.startsWith(BEARER) && delegator != null && !delegator.isBlank()
                && key.matches(authorization.substring(BEARER.length()))) {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new AgentAuthentication(delegator, AGENT_ID));
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }
}
