package com.parking.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Global Exception Handler — Merkezi Hata Yönetimi
 *
 * @RestControllerAdvice:
 *   - Tüm @RestController'larda fırlatılan exception'ları yakalar
 *   - @ControllerAdvice + @ResponseBody kombinasyonu
 *   - Her controller'da ayrı try-catch yazmaktan kurtarır
 *
 * @ExceptionHandler(ExceptionClass.class):
 *   - Bu exception türü fırlatıldığında bu metod çalışır
 *   - ResponseEntity ile HTTP status + body birlikte döndürülür
 *
 * Önceden: Her controller metodunda try-catch
 * Şimdi: Sadece exception fırlat, handler yakalar
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /*
     * @Valid annotation ile tetiklenen validation hatalarını yakalar
     * Örn: @NotBlank alanı boş gönderildiğinde
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        // Tüm field hatalarını topla: {"plateNumber": "Plaka boş olamaz"}
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)         // 400
                .body(buildErrorResponse("Validation hatası", 400, fieldErrors));
    }

    // Uygulama mantığı hataları (slot dolu, araç bulunamadı vb.)
    @ExceptionHandler(ParkingException.class)
    public ResponseEntity<Map<String, Object>> handleParkingException(ParkingException ex) {
        return ResponseEntity
                .status(ex.getStatusCode())
                .body(buildErrorResponse(ex.getMessage(), ex.getStatusCode(), null));
    }

    // Beklenmedik hatalar — 500 Internal Server Error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)   // 500
                .body(buildErrorResponse("Beklenmeyen bir hata oluştu", 500, null));
    }

    // Tutarlı hata yanıtı yapısı oluştur
    private Map<String, Object> buildErrorResponse(String message, int status, Object details) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status);
        body.put("message", message);
        if (details != null) body.put("details", details);
        return body;
    }
}
