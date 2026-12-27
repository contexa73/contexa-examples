package io.contexa.contexaexampledocuments.agent;

import io.contexa.contexaexampledocuments.control.ControlSelection;
import io.contexa.contexaexampledocuments.document.RequestFacts;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** What an agent may call for the employee who delegated work to it. */
@RestController
class AgentApiController {

    private final DrawingHistory history;
    private final ProtectedDrawingHistory protectedHistory;
    private final ControlSelection controls;

    AgentApiController(DrawingHistory history, ProtectedDrawingHistory protectedHistory, ControlSelection controls) {
        this.history = history;
        this.protectedHistory = protectedHistory;
        this.controls = controls;
    }

    @GetMapping("/agent-api/drawings")
    List<DrawingRevision> drawings(@RequestParam String project, @RequestParam int items, HttpServletRequest request,
                                   Authentication agent) {
        int stored = history.stored(project);
        if (items < 1 || items > stored) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        RequestFacts.drawingHistory(request, project, items, stored);
        return switch (controls.of(agent.getName())) {
            case NONE, THRESHOLD -> history.latest(project, items);
            case CONTEXA_ASYNC, CONTEXA_SYNC -> protectedHistory.export(project, items);
        };
    }
}
