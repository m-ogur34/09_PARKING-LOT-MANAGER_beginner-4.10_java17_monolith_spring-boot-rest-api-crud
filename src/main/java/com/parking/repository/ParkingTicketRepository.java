package com.parking.repository;

import com.parking.model.ParkingTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ParkingTicketRepository extends JpaRepository<ParkingTicket, Long> {

    // Plakaya göre aktif (çıkış yapmamış) fişi bul
    // exitTime IS NULL → araç hâlâ parkta
    Optional<ParkingTicket> findByPlateNumberAndExitTimeIsNull(String plateNumber);

    // Tüm aktif fişler
    List<ParkingTicket> findByExitTimeIsNull();

    // Plakaya göre tüm geçmiş parklar
    List<ParkingTicket> findByPlateNumberOrderByEntryTimeDesc(String plateNumber);

    // Belirli tarih aralığında giren araçlar
    List<ParkingTicket> findByEntryTimeBetween(LocalDateTime start, LocalDateTime end);

    // Ticket numarasına göre bul
    Optional<ParkingTicket> findByTicketNumber(String ticketNumber);

    /*
     * Günlük gelir hesabı — JPQL aggregate fonksiyon
     * SUM(t.fee) → toplam ücret
     * t.exitTime >= :start → bugün çıkan araçlar
     * t.paid = true → sadece ödenmiş fişler
     */
    @Query("SELECT COALESCE(SUM(t.fee), 0) FROM ParkingTicket t " +
           "WHERE t.exitTime >= :start AND t.paid = true")
    BigDecimal getTotalRevenueFrom(@Param("start") LocalDateTime start);

    // Bugün park eden araç sayısı
    @Query("SELECT COUNT(t) FROM ParkingTicket t WHERE t.entryTime >= :today")
    long countTodayEntries(@Param("today") LocalDateTime today);

    // Slot'a göre son aktif fiş
    @Query("SELECT t FROM ParkingTicket t WHERE t.slot.id = :slotId AND t.exitTime IS NULL")
    Optional<ParkingTicket> findActiveTicketBySlotId(@Param("slotId") Long slotId);
}
