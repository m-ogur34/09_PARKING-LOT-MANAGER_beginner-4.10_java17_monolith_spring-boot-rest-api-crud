package com.parking.model;

import jakarta.persistence.*;

/**
 * JPA Entity — Park Yeri
 *
 * @Entity  → Bu class bir DB tablosunu temsil eder
 * @Table   → Tablo adını belirtir (belirtilmezse class adı kullanılır)
 *
 * ORM (Object-Relational Mapping) mantığı:
 *   Java Class  ↔  DB Table
 *   Field       ↔  Column
 *   Object      ↔  Row
 *   @Id field   ↔  Primary Key
 *
 * Hibernate bu annotation'ları okuyarak SQL üretir:
 *   new ParkingSlot(...) → INSERT INTO parking_slots (...)
 *   repository.findById(1) → SELECT * FROM parking_slots WHERE id = 1
 */
@Entity
@Table(name = "parking_slots")
public class ParkingSlot {

    /*
     * @Id → Primary Key (her kayıt için benzersiz tanımlayıcı)
     * @GeneratedValue → ID'yi kim üretir?
     *   GenerationType.IDENTITY → DB AUTO_INCREMENT kullanır (H2, MySQL)
     *   GenerationType.SEQUENCE → DB sequence kullanır (PostgreSQL, Oracle önerilir)
     *   GenerationType.AUTO     → Hibernate hangi stratejiyi kullanacağına karar verir
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * @Column annotation:
     *   name    → DB'deki kolon adı (camelCase yerine snake_case)
     *   nullable→ NOT NULL constraint
     *   unique  → UNIQUE constraint
     *   length  → VARCHAR uzunluğu (default 255)
     */
    @Column(name = "slot_number", nullable = false, unique = true)
    private int slotNumber;

    @Column(name = "floor_number", nullable = false)
    private int floorNumber;    // Hangi katta (0 = zemin)

    /*
     * @Enumerated → Enum'u DB'ye nasıl kaydedelim?
     *   EnumType.STRING  → "AVAILABLE", "OCCUPIED" string olarak saklar (okunabilir)
     *   EnumType.ORDINAL → 0, 1, 2 int olarak saklar (yer tasarrufu ama kırılgan!)
     *                      ORDINAL kullanma — enum'a yeni eleman eklersen sıra kayar!
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SlotStatus status = SlotStatus.AVAILABLE;

    /*
     * Hangi araç tipi için uygun?
     * null → herkese açık, belirli bir tipe kısıtlama yok
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type")
    private VehicleType vehicleType;    // null = herkese açık

    @Column(name = "is_vip", nullable = false)
    private boolean vip = false;        // VIP müşteri için ayrılmış mı?

    @Column(name = "is_covered", nullable = false)
    private boolean covered = true;     // Kapalı otopark mı?

    // JPA için no-arg constructor zorunlu
    public ParkingSlot() {}

    public ParkingSlot(int slotNumber, int floorNumber, VehicleType vehicleType) {
        this.slotNumber = slotNumber;
        this.floorNumber = floorNumber;
        this.vehicleType = vehicleType;
    }

    // Uygun slot mu? — hem status hem tip kontrolü
    public boolean isAvailableFor(VehicleType type) {
        if (status != SlotStatus.AVAILABLE) return false;
        // Slot belirli bir tip için ayrılmışsa sadece o tip kullanabilir
        if (this.vehicleType != null && this.vehicleType != type) return false;
        return true;
    }

    // Getters & Setters
    public Long getId() { return id; }
    public int getSlotNumber() { return slotNumber; }
    public void setSlotNumber(int slotNumber) { this.slotNumber = slotNumber; }
    public int getFloorNumber() { return floorNumber; }
    public void setFloorNumber(int floorNumber) { this.floorNumber = floorNumber; }
    public SlotStatus getStatus() { return status; }
    public void setStatus(SlotStatus status) { this.status = status; }
    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }
    public boolean isVip() { return vip; }
    public void setVip(boolean vip) { this.vip = vip; }
    public boolean isCovered() { return covered; }
    public void setCovered(boolean covered) { this.covered = covered; }
}
