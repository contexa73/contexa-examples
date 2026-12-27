package io.contexa.contexaexampledocuments.control;

import io.contexa.contexaexampledocuments.history.RequestHistory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** A usual rule on the amount: so many downloads an hour, whatever the documents are. */
@Component
public class ThresholdRule {

    private final RequestHistory history;
    private final int perHour;

    ThresholdRule(RequestHistory history, @Value("${example.threshold.per-hour:10}") int perHour) {
        this.history = history;
        this.perHour = perHour;
    }

    public int perHour() {
        return perHour;
    }

    public boolean exceeded(String accountId) {
        return history.deliveredSince(accountId, ControlMode.THRESHOLD, Instant.now().minus(Duration.ofHours(1)))
                >= perHour;
    }
}
