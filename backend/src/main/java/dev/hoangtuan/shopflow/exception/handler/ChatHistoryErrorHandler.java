package dev.hoangtuan.shopflow.exception.handler;

import dev.hoangtuan.shopflow.controller.ChatHistoryController;
import java.util.NoSuchElementException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = ChatHistoryController.class)
public class ChatHistoryErrorHandler {
  @ExceptionHandler({IllegalArgumentException.class, MethodArgumentTypeMismatchException.class})
  ResponseEntity<ErrorResponse> invalidQuery(Exception exception) {
    return ResponseEntity.badRequest().body(new ErrorResponse(exception.getMessage(), 400));
  }

  @ExceptionHandler(NoSuchElementException.class)
  ResponseEntity<ErrorResponse> notFound(NoSuchElementException exception) {
    return ResponseEntity.status(404).body(new ErrorResponse(exception.getMessage(), 404));
  }

  private record ErrorResponse(String message, int status) {}
}
