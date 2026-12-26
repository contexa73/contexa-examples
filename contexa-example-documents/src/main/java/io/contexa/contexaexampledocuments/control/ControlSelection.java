package io.contexa.contexaexampledocuments.control;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The control each account chose for the demonstration. A real application has one control and no such choice. */
@Component
public class ControlSelection {

    private final Map<String, ControlMode> chosen = new ConcurrentHashMap<>();

    public ControlMode of(String accountId) {
        return chosen.getOrDefault(accountId, ControlMode.CONTEXA_ASYNC);
    }

    public void choose(String accountId, ControlMode mode) {
        chosen.put(accountId, mode);
    }
}
