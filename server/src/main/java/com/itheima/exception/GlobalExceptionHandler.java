package com.itheima.exception;

import com.itheima.pojo.Result;
import com.itheima.service.ErrorLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @Autowired
    private ErrorLogService errorLogService;

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        return Result.error(e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getDefaultMessage())
                .findFirst()
                .orElse("参数校验失败");
        return Result.error(msg);
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e, HttpServletRequest request) {
        if (isClientError(e)) {
            log.warn("客户端请求异常: {} {} - {}",
                    request.getMethod(), request.getRequestURI(), e.getMessage());
            return Result.error("请求无效");
        }
        log.error("系统异常", e);
        errorLogService.record(e, request.getMethod(), request.getRequestURI(), 500);
        return Result.error("服务器内部错误");
    }

    /** 4xx 类异常（未匹配路径、参数类型错误、畸形 JSON 等）不是服务故障，不写报错日志。 */
    private boolean isClientError(Exception e) {
        if (e instanceof ErrorResponse errorResponse) {
            return errorResponse.getStatusCode().is4xxClientError();
        }
        return e instanceof MethodArgumentTypeMismatchException
                || e instanceof HttpMessageNotReadableException;
    }
}
