
package com.mutamar.identity.exception;

import com.mutamar.common.exception.ForbiddenException;
import com.mutamar.common.exception.ResourceNotFoundException;
import com.mutamar.common.exception.ValidationException;
import com.mutamar.submission.exception.CfpClosedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyUsedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleEmailAlreadyUsed(EmailAlreadyUsedException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleUserNotFound(UserNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleResourceNotFound(ResourceNotFoundException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleForbidden(ForbiddenException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(ValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(ValidationException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(CfpClosedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleCfpClosed(CfpClosedException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(com.mutamar.submission.exception.ConflictOfInterestException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleSubmissionCoi(com.mutamar.submission.exception.ConflictOfInterestException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    @ExceptionHandler(com.mutamar.review.exception.ConflictOfInterestException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleReviewCoi(com.mutamar.review.exception.ConflictOfInterestException ex) {
        return new ErrorResponse(ex.getMessage());
    }

    public record ErrorResponse(String message) {}
}
