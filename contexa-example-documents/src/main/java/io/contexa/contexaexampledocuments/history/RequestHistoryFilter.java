package io.contexa.contexaexampledocuments.history;

import io.contexa.contexacore.autonomous.utils.RequestInfoExtractor;
import io.contexa.contexaexampledocuments.account.Account;
import io.contexa.contexaexampledocuments.account.SignedInAccount;
import io.contexa.contexaexampledocuments.control.ControlMode;
import io.contexa.contexaexampledocuments.control.ControlSelection;
import io.contexa.contexaexampledocuments.control.ThresholdRule;
import io.contexa.contexaexampledocuments.document.Document;
import io.contexa.contexaexampledocuments.document.DocumentRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Notes every download request with the status the client received, whoever answered it: this application, its
 * security, or Contexa. It runs outside all of them. It also applies the threshold rule, the usual control the example
 * compares Contexa with.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
class RequestHistoryFilter extends OncePerRequestFilter {

    private static final Pattern FILE = Pattern.compile("/documents/(\\d{1,6})/file");
    private static final String ARCHIVE = "/documents/archive";

    private final RequestHistory history;
    private final SignedInAccount accounts;
    private final DocumentRepository documents;
    private final ControlSelection controls;
    private final ThresholdRule threshold;

    RequestHistoryFilter(RequestHistory history, SignedInAccount accounts, DocumentRepository documents,
                         ControlSelection controls, ThresholdRule threshold) {
        this.history = history;
        this.accounts = accounts;
        this.documents = documents;
        this.controls = controls;
        this.threshold = threshold;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.equals(ARCHIVE) && !FILE.matcher(path).matches();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String accountId = accounts.find(request).map(Account::id).orElse(null);
        if (accountId == null) {
            chain.doFilter(request, response);
            return;
        }
        ControlMode control = controls.of(accountId);
        RequestEntry entry = open(accountId, request, control);
        entry.attach(request);
        if (control == ControlMode.THRESHOLD && threshold.exceeded(accountId)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            entry.answered(HttpStatus.TOO_MANY_REQUESTS.value(), null, false);
            return;
        }
        try {
            chain.doFilter(request, response);
        } finally {
            entry.answered(response.getStatus(), requestId(request), request.isAsyncStarted());
        }
    }

    private RequestEntry open(String accountId, HttpServletRequest request, ControlMode control) {
        Matcher file = FILE.matcher(request.getRequestURI().substring(request.getContextPath().length()));
        if (file.matches()) {
            Document document = documents.find(Integer.parseInt(file.group(1))).orElse(null);
            return history.open(accountId, Integer.valueOf(file.group(1)),
                    document == null ? null : document.projectKey(), document == null ? null : document.groupKey(), control);
        }
        return history.open(accountId, null, request.getParameter("project"), request.getParameter("group"), control);
    }

    private static String requestId(HttpServletRequest request) {
        Object id = request.getAttribute(RequestInfoExtractor.REQUEST_ID_ATTRIBUTE);
        return id == null ? null : id.toString();
    }
}
