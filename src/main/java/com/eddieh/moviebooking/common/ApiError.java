package com.eddieh.moviebooking.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(int status, String error, String message,
                       String path, Instant timestamp, Map<String, String> errors) {
    public static ApiError of(HttpStatus s, String message, String path) {
        return new ApiError(s.value(), s.getReasonPhrase(), message, path, Instant.now(), null);
    }
}
