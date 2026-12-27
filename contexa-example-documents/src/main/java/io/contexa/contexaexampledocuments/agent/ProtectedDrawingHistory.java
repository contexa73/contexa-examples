package io.contexa.contexaexampledocuments.agent;

import io.contexa.contexacommon.annotation.Protectable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The same revisions, decided by Contexa before they leave. An export cannot be taken back, so it is decided first,
 * every time. Contexa weighs the request against what the employee delegated to the agent.
 */
@Service
public class ProtectedDrawingHistory {

    private final DrawingHistory history;

    ProtectedDrawingHistory(DrawingHistory history) {
        this.history = history;
    }

    @Protectable(sync = true, category = "DRAWING_HISTORY", actions = "EXPORT")
    public List<DrawingRevision> export(String projectKey, int items) {
        return history.latest(projectKey, items);
    }
}
