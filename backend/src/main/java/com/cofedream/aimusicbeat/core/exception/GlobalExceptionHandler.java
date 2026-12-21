package com.cofedream.aimusicbeat.core.exception;

import com.cofedream.aimusicbeat.core.domain.R;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Optional;

/**
 * Global exception handler
 *
 * @author ruoyi
 */
@Order(GlobalExceptionHandler.ORDER)
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public static final int ORDER = Integer.MAX_VALUE - 10;

    /**
     * Illegal argument exception
     */
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public R<?> handleIllegalArgumentException(RuntimeException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("Request URI '{}', illegal argument '{}'", requestURI, e.getMessage(),e);
        return R.fail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /**
     * Intercept unknown runtime exceptions
     */
    @ExceptionHandler(RuntimeException.class)
    public R<?> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("Request URI '{}', unknown exception occurred.", requestURI, e);
        return R.fail(e.getMessage());
    }

    /**
     * System exception
     */
    @ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("Request URI '{}', system exception occurred.", requestURI, e);
        return R.fail(e.getMessage());
    }

    /**
     * Custom validation exception
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<?> methodArgumentNotValidException(MethodArgumentNotValidException e) {
        return R.fail(Optional.of(e).map(BindException::getBindingResult)
                .map(Errors::getFieldError)
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .orElse(""));
    }

}
