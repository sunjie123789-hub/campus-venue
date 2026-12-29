package edu.campus.venue.exception;

import java.util.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            org.springframework.web.bind.ServletRequestBindingException.class})
    ResponseEntity<?> invalidRequest(Exception e) {
        return error(new ResponseStatusException(HttpStatus.BAD_REQUEST,"请求参数缺失或格式错误"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> error(ResponseStatusException e){
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("code","HTTP_"+e.getStatusCode().value(),"message",String.valueOf(e.getReason()),"requestId",UUID.randomUUID()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(){
        return error(new ResponseStatusException(HttpStatus.CONFLICT,"数据冲突，请刷新后重试"));
    }
}
