package com.cofedream.aimusicbeat.core.exception;

import lombok.Getter;
import lombok.Setter;
import org.springframework.http.HttpStatus;

/**
 * Business exception
 */
@Getter
@Setter
public final class ServiceException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	/**
	 * Error code
	 */
	private Integer code;

	/**
	 * Error message
	 */
	private String message;

	/**
	 * Error detail for internal debugging
	 * <p>
	 * Same design as {@link CommonResult#getDetailMessage()}
	 */
	private String detailMessage;

	/**
	 * Empty constructor to avoid deserialization issues
	 */
	public ServiceException() {
	}

	public ServiceException(String message) {
		this.message = message;
	}

	public ServiceException(String message, Integer code) {
		this.message = message;
		this.code = code;
	}
	public ServiceException(String message, HttpStatus httpStatus) {
		this(message, httpStatus.value());
	}

}