package com.newgen.tsqlanalyzer.api;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler({ IllegalArgumentException.class, MethodArgumentNotValidException.class })
	public ResponseEntity<Map<String, Object>> badRequest(Exception exception, HttpServletRequest request) {

		String detail;

		if (exception instanceof MethodArgumentNotValidException) {
			MethodArgumentNotValidException validation = (MethodArgumentNotValidException) exception;

			detail = validation.getBindingResult().getAllErrors().stream().findFirst()
					.map(error -> error.getDefaultMessage() == null ? "Invalid request" : error.getDefaultMessage())
					.orElse("Invalid request");
		} else {
			detail = exception.getMessage();
		}

		return buildResponse(HttpStatus.BAD_REQUEST, detail, request);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<Map<String, Object>> uploadTooLarge(MaxUploadSizeExceededException exception,
			HttpServletRequest request) {

		return buildResponse(HttpStatus.PAYLOAD_TOO_LARGE, "Uploaded file is too large", request);
	}

	@ExceptionHandler(IOException.class)
	public ResponseEntity<Map<String, Object>> ioError(IOException exception, HttpServletRequest request) {

		return buildResponse(HttpStatus.BAD_REQUEST, "Unable to read the uploaded file", request);
	}

	private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String detail,
			HttpServletRequest request) {

		Map<String, Object> body = new LinkedHashMap<>();
		body.put("status", status.value());
		body.put("error", status.getReasonPhrase());
		body.put("message", detail);
		body.put("path", request.getRequestURI());

		return new ResponseEntity<>(body, status);
	}
}