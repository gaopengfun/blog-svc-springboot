package com.genesis.blog.webapp.exception;

import com.genesis.blog.webapp.dtos.TranslateResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<TranslateResponse<Object>> handleUnauthorized(UnauthorizedException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(TranslateResponse.fail(e.getMessage()));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<TranslateResponse<Object>> handleNotFound(NotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(TranslateResponse.fail(e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<TranslateResponse<Object>> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(TranslateResponse.fail(e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<TranslateResponse<Object>> handleParseException(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
    }

    /**
     * 框架级 4xx 必须在兜底 Exception 之前单独映射，否则会被统一改写成 500，
     * 客户端错误与服务端故障就无法区分。
     */
    @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseEntity<TranslateResponse<Object>> handleMissingRequestParameter(Exception e) {
        return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
    }

    /**
     * 参数类型转换/表单绑定失败属于客户端错误，必须映射为 400，
     * 否则会落到兜底 Exception 处理器被伪装成 500。
     */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, BindException.class})
    public ResponseEntity<TranslateResponse<Object>> handleRequestBindingError(Exception e) {
        return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<TranslateResponse<Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(TranslateResponse.fail("method not allowed"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<TranslateResponse<Object>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(TranslateResponse.fail("unsupported media type"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<TranslateResponse<Object>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(TranslateResponse.fail("file too large"));
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<TranslateResponse<Object>> handleMultipart(MultipartException e) {
        return ResponseEntity.badRequest().body(TranslateResponse.fail("invalid request"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<TranslateResponse<Object>> handleException(Exception e) {
        logger.error("unhandled exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(TranslateResponse.fail("internal error"));
    }
}
