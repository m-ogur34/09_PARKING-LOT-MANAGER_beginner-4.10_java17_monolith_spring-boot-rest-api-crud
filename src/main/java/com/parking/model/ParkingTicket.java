package com.parking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Park Fişi (Ticket) Entity
 *
 * İlişki: ParkingTicket → ParkingSlot (ManyToOne)
 *   - Bir slot'ta zamanla birden fazla araç park edebilir
 *   - Ama bir fişe tek bir slot karşılık gelir
 *
 * @ManyToOne: N fiş → 1 slot (çok→bir)
 * @JoinColumn: foreign key kolonunun adı
 */
@Entity
@Table(name = "parking_tickets")
public class ParkingTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_number", nullable = false, unique = true, length = 20)
    private String ticketNumber;    // Benzersiz fiş numarası (örn: PKT-20240517-001)

    @Column(name = "plate_number", nullable = false, length = 15)
    private String plateNumber;     // Araç plakası

    /*
     * @Enumerated(EnumType.STRING) ile enum → DB'de string saklanır
     * Örn: "CAR", "MOTORCYCLE", "TRUCK"
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false)
    private VehicleType vehicleType;

    /*
     * @ManyToOne — JPA ilişki annotation'u
     * fetch = FetchType.LAZY (varsayılan):
     *   - ParkingTicket sorgulandığında ParkingSlot ayrı bir SQL ile getirilir
     *   - Performans için: sadece ihtiyaç duyulunca yükler
     *   - EAGER: her sorguda JOIN yapar (küçük veri için OK, büyük için sorun)
     *
     * @JoinColumn:
     *   - name = "slot_id" → tickets tablosunda "slot_id" kolonu oluşur
     *   - Bu kolon parking_slots.id'ye referans verir (FOREIGN KEY)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "slot_id", nullable = false)
    private ParkingSlot slot;

    @Column(name = "entry_time", nullable = false)
    private LocalDateTime entryTime;    // Giriş zamanı

    @Column(name = "exit_time")
    private LocalDateTime exitTime;     // Çıkış zamanı (null = hâlâ park)

    /*
     * BigDecimal — Para için neden double değil?
     *   double 0.1 + 0.2 = 0.30000000000000004 (floating point hatası!)
     *   BigDecimal 0.1 + 0.2 = 0.3 (kesin)
     *
     *   Finans uygulamalarında ALWAYS BigDecimal kullan.
     *   @Column(precision=10, scale=2) → MAX 99999999.99 TL
     */
    @Column(name = "fee", precision = 10, scale = 2)
    private BigDecimal fee;             // Ödenen ücret (null = çıkış yapılmadı)

    @Column(name = "is_paid", nullable = false)
    private boolean paid = false;

    // JPA için no-arg constructor
    public ParkingTicket() {}

    public ParkingTicket(String ticketNumber, String plateNumber, VehicleType vehicleType, ParkingSlot slot) {
        this.ticketNumber = ticketNumber;
        this.plateNumber = plateNumber;
        this.vehicleType = vehicleType;
        this.slot = slot;
        this.entryTime = LocalDateTime.now();
    }

    // Park süresi hesabı — Duration (Java 8+ Time API)
    public long getParkingMinutes() {
        LocalDateTime end = exitTime != null ? exitTime : LocalDateTime.now();
        // Duration.between: iki zaman arasındaki farkı hesaplar
        return Duration.between(entryTime, end).toMinutes();
    }

    // Ücret hesabı — servis katmanına bırakılabilir ama model içinde basit hesaplama
    public BigDecimal calculateFee(double hourlyRate, int gracePeriodMinutes, double dailyMax) {
        long minutes = getParkingMinutes();

        // Tolerans süresi içindeyse ücretsiz
        if (minutes <= gracePeriodMinutes) return BigDecimal.ZERO;

        // Saatlik ücret hesabı: (dakika / 60) * saatlik_ücret
        // Math.ceil: 1.1 saat → 2 saat olarak hesaplanır (müşteri aleyhine değil)
        double hours = Math.ceil((double) minutes / 60);
        double calculated = hours * vehicleType.getHourlyRate();

        // Günlük maksimum ücret kontrolü
        double finalFee = Math.min(calculated, dailyMax);

        // double → BigDecimal dönüşümü (precision için String üzerinden)
        return new BigDecimal(String.valueOf(finalFee));
    }

    // Getters & Setters
    public Long getId() { return id; }
    public String getTicketNumber() { return ticketNumber; }
    public void setTicketNumber(String ticketNumber) { this.ticketNumber = ticketNumber; }
    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }
    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }
    public ParkingSlot getSlot() { return slot; }
    public void setSlot(ParkingSlot slot) { this.slot = slot; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public void setEntryTime(LocalDateTime entryTime) { this.entryTime = entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public void setExitTime(LocalDateTime exitTime) { this.exitTime = exitTime; }
    public BigDecimal getFee() { return fee; }
    public void setFee(BigDecimal fee) { this.fee = fee; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
}
