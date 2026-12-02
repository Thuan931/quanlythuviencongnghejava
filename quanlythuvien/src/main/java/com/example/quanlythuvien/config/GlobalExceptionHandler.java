package com.example.quanlythuvien.config;

import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Object handleBusiness(BusinessException ex, HttpServletRequest request,
                                 RedirectAttributes redirectAttributes) {
        if (isJsonRequest(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        redirectAttributes.addFlashAttribute("error", ex.getMessage());
        return "redirect:" + safeReferer(request);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Object handleValidation(Exception ex, HttpServletRequest request,
                                   RedirectAttributes redirectAttributes) {
        String message = "Dữ liệu nhập vào chưa hợp lệ. Vui lòng kiểm tra lại.";
        if (ex instanceof BindException bindException
                && bindException.getBindingResult().getFieldError() != null) {
            message = bindException.getBindingResult().getFieldError().getDefaultMessage();
        }
        if (isJsonRequest(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, message);
        }
        redirectAttributes.addFlashAttribute("error", message);
        return "redirect:" + safeReferer(request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        if (isJsonRequest(request)) {
            return jsonError(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này.");
        }
        return new org.springframework.web.servlet.ModelAndView("error/403", HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler({NotFoundException.class, NoResourceFoundException.class})
    public Object handleNotFound(Exception ex, HttpServletRequest request) {
        if (isJsonRequest(request)) {
            return jsonError(HttpStatus.NOT_FOUND, "Không tìm thấy tài nguyên yêu cầu.");
        }
        org.springframework.web.servlet.ModelAndView mav =
                new org.springframework.web.servlet.ModelAndView("error/404", HttpStatus.NOT_FOUND);
        mav.addObject("errorMessage", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Lỗi xử lý request {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        if (isJsonRequest(request)) {
            return jsonError(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Có lỗi xảy ra. Vui lòng thử lại hoặc liên hệ BookNest.");
        }
        org.springframework.web.servlet.ModelAndView mav =
                new org.springframework.web.servlet.ModelAndView("error/500");
        mav.addObject("errorMessage", ex.getMessage());
        return mav;
    }

    private boolean isJsonRequest(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        String requestedWith = request.getHeader("X-Requested-With");
        return request.getRequestURI().startsWith("/api/")
                || (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE))
                || "XMLHttpRequest".equalsIgnoreCase(requestedWith);
    }

    private ResponseEntity<Map<String, Object>> jsonError(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("message", message == null ? "Có lỗi xảy ra." : message);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    private String safeReferer(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null || referer.isBlank()) {
            return "/";
        }
        String uri = request.getRequestURI();
        if (referer.contains(uri)) {
            return "/";
        }
        return referer;
    }
}
