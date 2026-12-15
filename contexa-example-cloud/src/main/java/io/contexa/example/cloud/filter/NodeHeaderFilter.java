package io.contexa.example.cloud.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Stamps every HTTP response with {@value #HEADER_NAME} so callers can observe which node
 * ({@code app-1}, {@code app-2}, or {@code local}) served each request behind Nginx.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class NodeHeaderFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Contexa-Node";

    private final String nodeId;

    public NodeHeaderFilter(@Value("${contexa.example.node-id:${NODE_ID:local}}") String nodeId) {
        this.nodeId = nodeId;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        response.setHeader(HEADER_NAME, nodeId);
        filterChain.doFilter(request, response);
    }
}
