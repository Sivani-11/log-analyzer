package com.loganalyzer;

import java.time.ZonedDateTime;

/**
 * One parsed line of an access log.
 * A record is a compact immutable class: Java generates the constructor,
 * getters (ip(), status(), ...), equals, hashCode and toString for us.
 */
public record LogEntry(
        String ip,
        ZonedDateTime timestamp,
        String method,
        String path,
        int status,
        long bytes) {

    /** 4xx and 5xx responses count as errors. */
    public boolean isError() {
        return status >= 400;
    }

    public boolean isServerError() {
        return status >= 500;
    }
}
