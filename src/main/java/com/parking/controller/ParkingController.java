package com.parking.controller;

import com.parking.model.ParkingSlot;
import com.parking.model.ParkingTicket;
import com.parking.model.VehicleType;
import com.parking.service.ParkingService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller — HTTP katmanı
 *
 * @RestController:
 *   - @Controller + @ResponseBody kombinasyonu
 *   - Her metod dönüş değeri otomatik JSON'a çevrilir (Jackson)
 *
 * @RequestMapping("/api/parking"):
 *   - Tüm endpoint'lerin ortak prefix'i
 *
 * HTTP Metodları ve anlamları (RESTful kurallar):
 *   GET    → Veri okuma (idempotent, cache'lenebilir)
 *   POST   → Yeni kayıt oluştur (non-idempotent)
 *   PUT    → Tüm kaydı güncelle (idempotent)
 *   PATCH  → Kısmi güncelleme (idempotent)
 *   DELETE → Sil (idempotent)
 *
 * HTTP Status Kodları:
 *   200 OK          → Başarılı GET/PUT/PATCH
 *   201 Created     → Başarılı POST (yeni kayıt)
 *   204 No Content  → Başarılı DELETE
 *   400 Bad Request → Validation hatası
 *   404 Not Found   → Kayıt bulunamadı
 *   409 Conflict    → Çakışma (zaten var)
 *   503 Unavailable → Servis kullanılamaz (otopark dolu)
 */
@RestController
@RequestMapping("/api/parking")
@Validated   // method parameter validation (@NotBlank vb.) için
public class ParkingController {

    // Constructor injection — @Autowired gerekmez
    private final ParkingService service;

    public ParkingController(ParkingService service) {
        this.service = service;
    }

    // ── Araç Girişi ──────────────────────────────────────────────────────────

    /*
     * POST /api/parking/enter
     * Body: { "plateNumber": "34ABC123", "vehicleType": "CAR" }
     *
     * ResponseEntity<T>:
     * - T → response body tipi
     * - HTTP status + header + body kontrolü sağlar
     * - ResponseEntity.status(201).body(ticket) → hem status hem body set
     */
    @PostMapping("/enter")
    public ResponseEntity<ParkingTicket> enterParking(
            @RequestParam
            @NotBlank(message = "Plaka boş olamaz")
            @Pattern(regexp = "[0-9]{2}[A-Z]{1,3}[0-9]{1,4}", message = "Geçersiz plaka formatı")
            String plateNumber,

            @RequestParam(defaultValue = "CAR") VehicleType vehicleType) {

        ParkingTicket ticket = service.parkVehicle(plateNumber.toUpperCase(), vehicleType);

        // 201 Created — yeni kayıt oluşturuldu
        return ResponseEntity.status(HttpStatus.CREATED).body(ticket);
    }

    // ── Araç Çıkışı ──────────────────────────────────────────────────────────

    @PostMapping("/exit")
    public ResponseEntity<ParkingTicket> exitParking(@RequestParam String plateNumber) {
        ParkingTicket ticket = service.exitVehicle(plateNumber.toUpperCase());
        return ResponseEntity.ok(ticket);   // 200 OK
    }

    // ── Sorgular ─────────────────────────────────────────────────────────────

    @GetMapping("/slots/available")
    public ResponseEntity<List<ParkingSlot>> getAvailableSlots() {
        return ResponseEntity.ok(service.getAvailableSlots());
    }

    @GetMapping("/tickets/active")
    public ResponseEntity<List<ParkingTicket>> getActiveTickets() {
        return ResponseEntity.ok(service.getActiveTickets());
    }

    /*
     * @PathVariable — URL path'inden değer al
     * GET /api/parking/vehicle/34ABC123/history
     *                          ^^^^^^^^
     *                          plateNumber
     */
    @GetMapping("/vehicle/{plateNumber}/history")
    public ResponseEntity<List<ParkingTicket>> getVehicleHistory(
            @PathVariable String plateNumber) {
        return ResponseEntity.ok(service.getVehicleHistory(plateNumber.toUpperCase()));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(service.getDashboard());
    }

    // ── Slot Yönetimi ─────────────────────────────────────────────────────────

    /*
     * PATCH — kısmi güncelleme
     * PUT    — tam güncelleme (tüm body gönderilmeli)
     *
     * Burada sadece status değişiyor → PATCH uygun
     */
    @PatchMapping("/slots/{slotNumber}/maintenance")
    public ResponseEntity<ParkingSlot> setMaintenance(
            @PathVariable int slotNumber,
            @RequestParam boolean active) {
        return ResponseEntity.ok(service.setSlotMaintenance(slotNumber, active));
    }
}
