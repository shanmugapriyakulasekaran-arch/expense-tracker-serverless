package com.shanmugapriya.expensetracker.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Single shared, pre-configured ObjectMapper.
 *
 * Kept as a plain static utility (not a Spring bean) deliberately: Lambda has no
 * DI container here, and re-creating an ObjectMapper per invocation would waste
 * a small amount of time on every cold/warm start.
 */
public final class JsonUtil {

    public static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private JsonUtil() {
    }
}
