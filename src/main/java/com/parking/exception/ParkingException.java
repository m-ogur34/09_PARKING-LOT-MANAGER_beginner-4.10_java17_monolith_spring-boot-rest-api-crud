package com.parking.exception;

/**
 * Custom Exception Hiyerarşisi
 *
 * Neden custom exception kullanırız?
 *   - "IllegalArgumentException" yerine "ParkingSlotFullException" → anlam taşır
 *   - HTTP status code'u exception ile eşleştirebiliriz
 *   - Global exception handler (@ControllerAdvice) ile merkezi yönetim
 *
 * Exception türleri:
 *   Checked   → throws ile zorunlu bildirim (IOException, SQLException)
 *   Unchecked → RuntimeException alt sınıfı, try-catch zorunlu değil
 *
 * Spring projelerinde genelde Unchecked (RuntimeException) tercih edilir
 * çünkü service metodları her yerden çağrılabilir.
 */
public class ParkingException extends RuntimeException {

    // HTTP status kodu — controller advice'da kullanılır
    private final int statusCode;

    public ParkingException(String message, int statusCode) {
        super(message);             // RuntimeException'a mesajı ilet
        this.statusCode = statusCode;
    }

    public int getStatusCode() { return statusCode; }
}
