package com.cofedream.aimusicbeat.core.exception;

import com.cofedream.aimusicbeat.core.domain.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

/**
 * Database exception handler
 * @date : 2025-06-21
 */
@Slf4j
@Order(DatabaseException.ORDER)
@RestControllerAdvice
public class DatabaseException {
    public static final int ORDER = GlobalExceptionHandler.ORDER - 10;

    /**
     * SQL query error
     */
    @ExceptionHandler(SQLException.class)
    public R<?> sqlException(SQLException e) {
        log.error("SQL statement error", e);
        return R.fail("Data Query Fail");
    }

    /**
     * Database access error
     */
    @ExceptionHandler(DataAccessException.class)
    public R<?> dataAccessException(DataAccessException e) {
        log.error("Database access error", e);
        return R.fail("Data Query Fail");
    }
}
