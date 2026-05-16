package com.parking.repository;

import com.parking.model.ParkingSlot;
import com.parking.model.SlotStatus;
import com.parking.model.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA Repository
 *
 * JpaRepository<Entity, ID_Türü> extend edilir.
 * Interface'i implement etmeye GEREK YOK — Spring otomatik implement eder!
 *
 * Hazır gelen metodlar (JpaRepository'den):
 *   save(entity)          → INSERT veya UPDATE (id null ise INSERT)
 *   findById(id)          → SELECT WHERE id = ? → Optional<T>
 *   findAll()             → SELECT * → List<T>
 *   deleteById(id)        → DELETE WHERE id = ?
 *   count()               → SELECT COUNT(*)
 *   existsById(id)        → SELECT COUNT(*) > 0
 *
 * Method Naming Convention:
 *   findBy{Field}         → WHERE field = ?
 *   findBy{Field}And{Field} → WHERE f1 = ? AND f2 = ?
 *   findBy{Field}IsNull   → WHERE field IS NULL
 *   findBy{Field}In(list) → WHERE field IN (?)
 *   countBy{Field}        → SELECT COUNT(*) WHERE field = ?
 *
 * Spring bu metod isimlerini parse ederek otomatik SQL yazar!
 */
public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {

    // Method naming: findBy + Status → WHERE status = ?
    List<ParkingSlot> findByStatus(SlotStatus status);

    // AND koşulu: WHERE status = ? AND vehicle_type = ?
    List<ParkingSlot> findByStatusAndVehicleType(SlotStatus status, VehicleType vehicleType);

    // OR: vehicleType IS NULL (herkese açık) veya belirli tip
    List<ParkingSlot> findByStatusAndVehicleTypeOrStatusAndVehicleTypeIsNull(
            SlotStatus status1, VehicleType vehicleType,
            SlotStatus status2);

    // Kat bazlı boş slot'lar
    List<ParkingSlot> findByFloorNumberAndStatus(int floor, SlotStatus status);

    // COUNT sorgusu
    long countByStatus(SlotStatus status);

    // Slot numarasına göre tek kayıt (unique olduğu için Optional)
    Optional<ParkingSlot> findBySlotNumber(int slotNumber);

    /*
     * @Query ile JPQL (Java Persistence Query Language):
     * JPQL, SQL'e benzer ama tablo adı yerine Entity adı kullanır.
     *
     * SQL:  SELECT * FROM parking_slots WHERE status = 'AVAILABLE' AND (vehicle_type = ? OR vehicle_type IS NULL)
     * JPQL: SELECT s FROM ParkingSlot s WHERE s.status = :status AND (s.vehicleType = :type OR s.vehicleType IS NULL)
     *                     ^^^^^^^^^^^                  ^^^                              ^^^^
     *                     Entity adı                  Field adı (column değil!)        IS NULL koşulu
     *
     * :paramName → @Param("paramName") ile bağlanır
     */
    @Query("SELECT s FROM ParkingSlot s WHERE s.status = :status " +
           "AND (s.vehicleType = :type OR s.vehicleType IS NULL) " +
           "ORDER BY s.floorNumber ASC, s.slotNumber ASC")
    List<ParkingSlot> findAvailableSlotsForVehicleType(
            @Param("status") SlotStatus status,
            @Param("type") VehicleType type);

    /*
     * Native SQL sorgusu (JPQL değil):
     * nativeQuery = true → gerçek SQL yaz, Entity adı değil tablo adı kullan
     * Avantaj: DB'ye özgü fonksiyonlar kullanılabilir
     * Dezavantaj: DB bağımlı (H2'den PostgreSQL'e geçince sorgu değişebilir)
     */
    @Query(value = "SELECT floor_number, COUNT(*) as total, " +
                   "SUM(CASE WHEN status = 'AVAILABLE' THEN 1 ELSE 0 END) as available " +
                   "FROM parking_slots GROUP BY floor_number",
           nativeQuery = true)
    List<Object[]> getFloorStats();
}
