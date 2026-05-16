# 09 — Parking Lot Manager

**Difficulty:** Beginner (4/10) · **Java 17** · **Spring Boot 3.2.5** · **Monolith**

Spring Boot REST API temellerini öğrenmek için otopark yönetim sistemi.
JPA, Hibernate, H2 veritabanı, katmanlı mimari ve global exception handling.

---

## Öğrenilen Konular

### Spring Boot Temelleri
```
@SpringBootApplication → Auto-config + ComponentScan + Configuration
@RestController        → HTTP layer, JSON response
@Service               → Business logic layer
@Repository            → Data access layer
@Entity                → JPA ORM mapping
```

### Katmanlı Mimari (Layered Architecture)
```
HTTP Request
    ↓
ParkingController (@RestController)
    → Input validation, HTTP mapping
    ↓
ParkingService (@Service, @Transactional)
    → Business logic, transaction boundary
    ↓
ParkingSlotRepository / ParkingTicketRepository
    → Spring Data JPA (otomatik SQL)
    ↓
H2 Database (geliştirme) / PostgreSQL (prod)
```

### JPA Mapping
```java
@Entity                              // Bu class bir DB tablosu
@Table(name = "parking_slots")       // Tablo adı
public class ParkingSlot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // AUTO_INCREMENT
    private Long id;

    @Column(name = "slot_number", nullable = false, unique = true)
    private int slotNumber;

    @Enumerated(EnumType.STRING)     // "AVAILABLE" string olarak saklar
    private SlotStatus status;
}
```

### İlişkiler (Relationships)
```java
// ParkingTicket → ParkingSlot (Many-to-One)
@ManyToOne(fetch = FetchType.LAZY)   // Lazy: ihtiyaç olunca yükle
@JoinColumn(name = "slot_id")        // Foreign key kolonu
private ParkingSlot slot;
```

### Spring Data JPA Repository
```java
// Hazır metodlar (JpaRepository'den miras):
repository.save(entity)              // INSERT veya UPDATE
repository.findById(id)             // SELECT WHERE id = ?
repository.findAll()                // SELECT *
repository.deleteById(id)           // DELETE WHERE id = ?
repository.count()                  // SELECT COUNT(*)

// Method naming — SQL otomatik üretilir:
findByStatus(SlotStatus.AVAILABLE)  // WHERE status = 'AVAILABLE'
findByPlateNumberAndExitTimeIsNull(plate)  // WHERE plate = ? AND exit_time IS NULL
countByStatus(status)               // SELECT COUNT(*) WHERE status = ?

// @Query — özel JPQL:
@Query("SELECT s FROM ParkingSlot s WHERE s.status = :status AND (s.vehicleType = :type OR s.vehicleType IS NULL)")
List<ParkingSlot> findAvailableSlotsForVehicleType(@Param("status") SlotStatus s, @Param("type") VehicleType t);
```

### @Transactional
```java
// İki işlem ya birlikte başarılı ya ikisi de geri alınır
@Transactional
public ParkingTicket parkVehicle(String plate, VehicleType type) {
    slot.setStatus(OCCUPIED);    // İşlem 1: slot güncelle
    slotRepository.save(slot);

    ParkingTicket ticket = new ParkingTicket(...);
    return ticketRepository.save(ticket);  // İşlem 2: ticket kaydet
    // Burada exception → İşlem 1 de geri alınır (ROLLBACK)
}

// Sadece okuma için:
@Transactional(readOnly = true)    // Write lock almaz → daha hızlı
public List<ParkingSlot> getAvailableSlots() { ... }
```

### Global Exception Handler
```java
@RestControllerAdvice   // Tüm controller'lardan exception yakala
public class GlobalExceptionHandler {
    @ExceptionHandler(ParkingException.class)
    public ResponseEntity<Map<String, Object>> handleParkingException(ParkingException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(errorBody);
    }
}
// Artık her metotta try-catch yazmak gerekmez!
```

### Enum Kullanımı
```java
public enum VehicleType {
    MOTORCYCLE("Motosiklet", 0.5, 5.0),
    CAR("Otomobil", 1.0, 15.0),
    TRUCK("Kamyon", 2.0, 30.0);

    private final String displayName;
    private final double slotMultiplier;
    private final double hourlyRate;
    // ...
}
// String'e göre avantajı: tip güvenli, IDE desteği, switch ile kullanım
```

---

## REST API

| Method | URL | Açıklama | Status |
|--------|-----|----------|--------|
| POST | `/api/parking/enter?plateNumber=34ABC123&vehicleType=CAR` | Araç girişi | 201 |
| POST | `/api/parking/exit?plateNumber=34ABC123` | Araç çıkışı + ücret | 200 |
| GET | `/api/parking/slots/available` | Boş slotlar | 200 |
| GET | `/api/parking/tickets/active` | Aktif araçlar | 200 |
| GET | `/api/parking/vehicle/{plate}/history` | Araç geçmişi | 200 |
| GET | `/api/parking/dashboard` | Özet istatistik | 200 |
| PATCH | `/api/parking/slots/{no}/maintenance?active=true` | Bakım modu | 200 |

---

## Mülakat Soruları

**Q: @Transactional ne işe yarar? Neden önemli?**
A: Birden fazla DB işlemini atomik hale getirir. Ya hepsi başarılı (COMMIT) ya da biri başarısız olursa hepsi geri alınır (ROLLBACK). Para transferi, araç girişi+slot güncelleme gibi bütünlük gerektiren işlemler için kritik.

**Q: FetchType.LAZY vs EAGER farkı?**
A: LAZY: ilişkili entity'yi yalnızca erişildiğinde yükler (ayrı SQL). EAGER: her sorguda JOIN ile birlikte yükler. LAZY genellikle tercih edilir — gereksiz JOIN ve N+1 problemi önlenir.

**Q: @GeneratedValue stratejileri nelerdir?**
A: IDENTITY: DB AUTO_INCREMENT (MySQL, H2). SEQUENCE: DB sequence (PostgreSQL, Oracle — batch insert için daha iyi). AUTO: Hibernate seçer. TABLE: taşınabilir ama yavaş.

**Q: Spring Data Repository'de @Query ne zaman kullanılır?**
A: Method naming convention ile yazılamayan karmaşık sorgularda. OR koşulları, JOIN, GROUP BY, dinamik sorgular için.

**Q: GlobalExceptionHandler (@ControllerAdvice) avantajı?**
A: Her controller'da tekrarlayan try-catch bloklarını ortadan kaldırır. Merkezi, tutarlı hata yanıtı formatı sağlar. HTTP status ve hata mesajını tek yerden yönetir.

**Q: enum neden String/int'ten üstündür?**
A: Tip güvenliği — geçersiz değer compile-time'da yakalanır. IDE otomatik tamamlama. switch expression ile kullanım. Metod ve alan eklenebilir (EnumType ile DB'ye string olarak kaydet).

---

## Çalıştırma

```bash
# Uygulama başlat
mvn spring-boot:run

# H2 Console (DB'yi görmek için)
open http://localhost:8080/h2-console
# JDBC URL: jdbc:h2:mem:parkingdb
# Username: sa, Password: (boş)

# API Test
curl -X POST "http://localhost:8080/api/parking/enter?plateNumber=34ABC123&vehicleType=CAR"
curl -X POST "http://localhost:8080/api/parking/exit?plateNumber=34ABC123"
curl "http://localhost:8080/api/parking/dashboard"

# Testler
mvn test
```
