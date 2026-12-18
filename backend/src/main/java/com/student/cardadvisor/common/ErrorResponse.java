package com.student.cardadvisor.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** RFC 7807-like error body. `errors` is present only for validation failures. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        String path,
        List<FieldIssue> errors) {

    public record FieldIssue(String field, String message) {
    }

    public static ErrorResponse of(int status, String title, String detail, String path) {
        return new ErrorResponse("about:blank", title, status, detail, path, null);
    }

    public static ErrorResponse validation(String title, String detail, String path, List<FieldIssue> errors) {
        return new ErrorResponse("about:blank", title, 400, detail, path, errors);
    }
}
