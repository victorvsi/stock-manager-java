package com.victorvsi.stockmanager.common.http;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class RequestBodyTooLargeException extends ErrorResponseException {

    public RequestBodyTooLargeException(long maxBytes) {
        super(HttpStatus.CONTENT_TOO_LARGE, problem(maxBytes), null);
    }

    private static ProblemDetail problem(long maxBytes) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONTENT_TOO_LARGE, "The request body must not exceed " + maxBytes + " bytes.");
        problem.setTitle("Request body too large");
        return problem;
    }
}
