package br.com.forjaflow.shared.adapter.inbound.web;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsDomainFailuresToClientProblems() {
        assertProblem(handler.handleNotFound(new EntityNotFoundException("missing")), HttpStatus.NOT_FOUND, "missing");
        assertProblem(handler.handleInvalidArgument(new IllegalArgumentException("invalid")),
                HttpStatus.BAD_REQUEST, "invalid");
        assertProblem(handler.handleInvalidState(new IllegalStateException("conflict")),
                HttpStatus.CONFLICT, "conflict");
    }

    @Test
    void mapsRequestValidationFailuresToBadRequest() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "name", "must not be blank"));
        MethodArgumentNotValidException validation = mock(MethodArgumentNotValidException.class);
        when(validation.getBindingResult()).thenReturn(bindingResult);
        assertProblem(handler.handleValidation(validation), HttpStatus.BAD_REQUEST, "name: must not be blank");

        assertProblem(handler.handleMethodValidation(new ConstraintViolationException(Set.of())),
                HttpStatus.BAD_REQUEST, ErrorMessages.REQUEST_PARAMETERS_INVALID);
        assertProblem(handler.handleMalformedRequest(mock(HttpMessageNotReadableException.class)),
                HttpStatus.BAD_REQUEST, ErrorMessages.REQUEST_BODY_OR_PARAMETERS_INVALID);
        assertProblem(handler.handleMalformedRequest(
                        new MissingServletRequestParameterException("from", "LocalDate")),
                HttpStatus.BAD_REQUEST, ErrorMessages.REQUEST_BODY_OR_PARAMETERS_INVALID);
    }

    @Test
    void mapsDataConflictsAndUnexpectedFailures() {
        var conflict = handler.handleConflict(new DataIntegrityViolationException("duplicate"));
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertProblem(conflict.getBody(), HttpStatus.CONFLICT, ErrorMessages.REQUEST_CONFLICTS_WITH_EXISTING_DATA);

        var unexpected = handler.handleUnexpected(new RuntimeException("unexpected"));
        assertThat(unexpected.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertProblem(unexpected.getBody(), HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessages.UNEXPECTED_ERROR);
    }

    private static void assertProblem(ProblemDetail problem, HttpStatus status, String detail) {
        assertThat(problem.getStatus()).isEqualTo(status.value());
        assertThat(problem.getDetail()).isEqualTo(detail);
        assertThat(problem.getType().toString()).isEqualTo("about:blank");
    }
}
