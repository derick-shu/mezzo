package com.cofedream.aimusicbeat.core.exception;

import com.cofedream.aimusicbeat.core.domain.R;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Spring exception handler
 *
 * @author ruoyi
 */
@Order(SpringExceptionHandler.ORDER)
@RestControllerAdvice
@ConditionalOnWebApplication
public class SpringExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(SpringExceptionHandler.class);

    public static final int ORDER = GlobalExceptionHandler.ORDER - 10;

    /**
     * Request method not supported
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R<?> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
                                                    HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.warn("Request URI '{}', '{}' method not supported", requestURI, e.getMethod());
        return R.fail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /**
     * Missing required path variable in request path
     */
    @ExceptionHandler(MissingPathVariableException.class)
    public R<Void> handleMissingPathVariableException(MissingPathVariableException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.warn("Missing required path variable '{}' in request path, variableName:{}", requestURI,e.getVariableName());
        return R.fail(HttpStatus.BAD_REQUEST, String.format("Missing required path variable [%s] in request path", e.getVariableName()));
    }

    /**
     * Missing required request parameter
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public R<Void> handleMissingPathVariableException(MissingServletRequestParameterException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.warn("Missing required parameter '{}' in request, parameterName:{}", requestURI, e.getParameterName());
        return R.fail(HttpStatus.BAD_REQUEST, String.format("Missing required parameter [%s] in request", e.getParameterName()));
    }

    /**
     * Request parameter type mismatch
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public R<?> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.warn("Request parameter type mismatch '{}'.", requestURI, e);
        return R.fail(HttpStatus.BAD_REQUEST, String.format("Request parameter type mismatch: parameter [%s] requires type '%s', but input value is '%s'", e.getName(), e.getRequiredType().getName(), e.getValue()));
    }

    /**
     * Parameter validation failure exception
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<?> handleMethodArgumentNotValidException(MethodArgumentNotValidException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        List<ObjectError> allErrors = e.getAllErrors();
        String allErrorMsg = allErrors.stream().map(obj->{
            StringBuilder sb = new StringBuilder();
            if(obj instanceof FieldError fieldError){
                sb.append(fieldError.getField()).append(":");
            }
            sb.append(obj.getDefaultMessage());
            return sb.toString();
        }).collect(Collectors.joining(","));
        log.warn("Parameter validation failed, request URI '{}', error fields:{}", requestURI, allErrorMsg);
        String message = allErrors.get(0).getDefaultMessage();
        return R.fail(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Custom validation exception
     */
    @ExceptionHandler(BindException.class)
    public R<?> handleBindException(BindException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        String message = e.getAllErrors().stream().map(DefaultMessageSourceResolvable::getDefaultMessage).collect(Collectors.joining(","));
        log.warn("Request URI '{}', paramMap:{}, binding error:{}", requestURI, request.getParameterMap(), message);
        return R.fail(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * HTTP message not readable exception. <br>
     * Causes include (non-exhaustive): <br>
     * (1) Missing request body (RequestBody) exception; <br>
     * (2) Invalid format exception. E.g.: parameter expects a number, but the client sent a string that cannot be parsed as a number. <br>
     * (3) JSON parse exception (illegal JSON format). The payload is not valid JSON. E.g.: a String value in a key-value pair is not enclosed in double quotes. <br>
     * Examples:<br>
     * (1) Missing request body (RequestBody) exception. Error:
     * DefaultHandlerExceptionResolver : Resolved [org.springframework.http.converter.HttpMessageNotReadableException:
     * Required request body is missing:
     * public void com.example.web.user.controller.UserController.addUser(com.example.web.model.param.UserAddParam)]
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public R<?> handleHttpMessageNotReadableException(HttpMessageNotReadableException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.warn("Request URI '{}', HTTP message parse error:{}", requestURI, e.getLocalizedMessage());
        return R.fail(HttpStatus.BAD_REQUEST, "HTTP message parse error");
    }

}
