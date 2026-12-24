package com.dota2coach.api.exception;

import com.dota2coach.api.dto.response.ErrorResponse;
import com.dota2coach.api.service.CobrancaException;
import com.dota2coach.api.service.JobRejectedException;
import com.dota2coach.api.service.AdminException;
import com.dota2coach.api.service.AtendimentoException;
import com.dota2coach.api.service.PlanoInsuficienteException;
import com.dota2coach.api.service.RecorderException;
import com.dota2coach.api.service.RecordingNotConfiguredException;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.exception.PlayerNotFoundException;
import com.dota2coach.core.exception.ResourceNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Converte exceções em respostas de erro padronizadas, sem vazar detalhes internos. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(PlayerNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse playerNotFound(PlayerNotFoundException e) {
        return new ErrorResponse("PLAYER_NOT_FOUND", "Jogador não encontrado.");
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse notFound(ResourceNotFoundException e) {
        return new ErrorResponse("NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler({
        ConstraintViolationException.class,
        HandlerMethodValidationException.class,
        MethodArgumentTypeMismatchException.class,
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse invalidRequest(Exception e) {
        return new ErrorResponse("INVALID_REQUEST", "Parâmetro inválido.");
    }

    @ExceptionHandler(JobRejectedException.class)
    public ResponseEntity<ErrorResponse> jobRejected(JobRejectedException e) {
        HttpStatus status = switch (e.reason()) {
            case POSITION_REQUIRED, ALREADY_RUNNING -> HttpStatus.CONFLICT;
            case AI_LIMIT_REACHED, XRAY_LIMIT_REACHED -> HttpStatus.TOO_MANY_REQUESTS;
            case AI_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(e.reason().name(), e.getMessage()));
    }

    @ExceptionHandler(CobrancaException.class)
    public ResponseEntity<ErrorResponse> cobranca(CobrancaException e) {
        HttpStatus status = switch (e.reason()) {
            case BILLING_UNAVAILABLE, PROVIDER_ERROR -> HttpStatus.SERVICE_UNAVAILABLE;
            case ALREADY_SUBSCRIBED, NO_SUBSCRIPTION, REFUND_NOT_ALLOWED, TERMS_REQUIRED -> HttpStatus.CONFLICT;
            case INVALID_SIGNATURE -> HttpStatus.BAD_REQUEST;
        };
        if (e.reason() == CobrancaException.Reason.PROVIDER_ERROR) {
            log.warn("Stripe: {}", e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
        }
        return ResponseEntity.status(status).body(new ErrorResponse(e.reason().name(), e.getMessage()));
    }

    @ExceptionHandler(AtendimentoException.class)
    public ResponseEntity<ErrorResponse> atendimento(AtendimentoException e) {
        HttpStatus status = switch (e.reason()) {
            case MESSAGE_LIMIT_REACHED -> HttpStatus.TOO_MANY_REQUESTS;
            case MESSAGE_NOT_FOUND -> HttpStatus.NOT_FOUND;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(e.reason().name(), e.getMessage()));
    }

    @ExceptionHandler(AdminException.class)
    public ResponseEntity<ErrorResponse> admin(AdminException e) {
        HttpStatus status = switch (e.reason()) {
            case ADMIN_ONLY -> HttpStatus.FORBIDDEN;
            case INVALID_GRANT -> HttpStatus.BAD_REQUEST;
            case PAID_SUBSCRIPTION -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(e.reason().name(), e.getMessage()));
    }

    @ExceptionHandler(PlanoInsuficienteException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse planoInsuficiente(PlanoInsuficienteException e) {
        return new ErrorResponse("PLAN_REQUIRED", e.getMessage());
    }

    @ExceptionHandler(RecordingNotConfiguredException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse recordingNotConfigured(RecordingNotConfiguredException e) {
        return new ErrorResponse("GSI_TOKEN_MISSING", e.getMessage());
    }

    @ExceptionHandler(RecorderException.class)
    public ResponseEntity<ErrorResponse> recorder(RecorderException e) {
        HttpStatus status = switch (e.reason()) {
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case CODE_NOT_FOUND, DEVICE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_RECORDING -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(e.reason().name(), e.getMessage()));
    }

    @ExceptionHandler(ExternalServiceUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErrorResponse externalUnavailable(ExternalServiceUnavailableException e) {
        log.warn("Serviço externo indisponível", e);
        return new ErrorResponse("EXTERNAL_SERVICE_UNAVAILABLE",
                "Fonte de dados temporariamente indisponível. Tente de novo em alguns minutos.");
    }
}
