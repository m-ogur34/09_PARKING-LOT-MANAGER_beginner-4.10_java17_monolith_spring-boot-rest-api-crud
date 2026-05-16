package com.parking.service;

import com.parking.exception.ParkingException;
import com.parking.model.ParkingSlot;
import com.parking.model.ParkingTicket;
import com.parking.model.SlotStatus;
import com.parking.model.VehicleType;
import com.parking.repository.ParkingSlotRepository;
import com.parking.repository.ParkingTicketRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Servis Katmanı (Service Layer) — İş Mantığı
 *
 * Katmanlı Mimari (Layered Architecture):
 *   Controller → Service → Repository → Database
 *
 *   Controller: HTTP request/response, input validation
 *   Service:    İş mantığı, transaction yönetimi
 *   Repository: DB erişimi
 *
 * @Service: Spring bu sınıfı bir bean olarak yönetir
 * @Transactional: Metod bir transaction içinde çalışır
 *   - Başarılı → COMMIT (DB'ye kalıcı yaz)
 *   - Exception → ROLLBACK (tüm değişiklikleri geri al)
 *
 * Örnek: araç girişinde hem slot güncelle hem ticket kaydet
 *   Eğer ticket kaydederken hata olursa slot güncellemesi de geri alınır!
 *   @Transactional olmasaydı slot dolu ama ticket yok olabilirdi.
 */
@Service
@Transactional  // Tüm public metodlar default olarak transactional
public class ParkingService {

    private final ParkingSlotRepository slotRepository;
    private final ParkingTicketRepository ticketRepository;

    /*
     * @Value — application.yml'daki değerleri inject et
     * ${parking.hourly-rate:15.0} → yoksa 15.0 kullan (default değer)
     */
    @Value("${parking.hourly-rate:15.0}")
    private double hourlyRate;

    @Value("${parking.daily-max:150.0}")
    private double dailyMax;

    @Value("${parking.grace-period:15}")
    private int gracePeriodMinutes;

    // AtomicInteger: thread-safe sayaç (eş zamanlı isteklerde güvenli)
    private final AtomicInteger ticketCounter = new AtomicInteger(1);

    /*
     * Constructor Injection (tavsiye edilen DI yöntemi):
     * - @Autowired kullanmaya gerek yok (tek constructor varsa Spring otomatik inject eder)
     * - final field'lar → immutable → test edilmesi kolay
     * - Field injection (@Autowired private X x) → final kullanamaz, test zor
     */
    public ParkingService(ParkingSlotRepository slotRepository,
                          ParkingTicketRepository ticketRepository) {
        this.slotRepository = slotRepository;
        this.ticketRepository = ticketRepository;
    }

    // ── Araç Girişi ──────────────────────────────────────────────────────────

    /*
     * @Transactional(rollbackFor = Exception.class):
     * Default: sadece RuntimeException'da rollback
     * rollbackFor: Checked Exception'larda da rollback
     *
     * Bu metod:
     * 1. Uygun slot bul
     * 2. Slot'u OCCUPIED yap (slot güncelle)
     * 3. Ticket oluştur (ticket kaydet)
     * İkisi birlikte transaction — biri başarısız → ikisi de geri alınır
     */
    public ParkingTicket parkVehicle(String plateNumber, VehicleType vehicleType) {
        // 1. Araç zaten parkta mı?
        if (ticketRepository.findByPlateNumberAndExitTimeIsNull(plateNumber).isPresent()) {
            // 409 Conflict → bu araç zaten içeride
            throw new ParkingException(
                    "'" + plateNumber + "' plakalı araç zaten parkta", 409);
        }

        // 2. Uygun slot bul (araç tipine uygun, boş)
        List<ParkingSlot> availableSlots = slotRepository.findAvailableSlotsForVehicleType(
                SlotStatus.AVAILABLE, vehicleType);

        if (availableSlots.isEmpty()) {
            // 503 Service Unavailable → otopark dolu
            throw new ParkingException(
                    vehicleType.getDisplayName() + " için uygun slot bulunamadı", 503);
        }

        // 3. İlk uygun slot'u seç (sıralı — zemin kat, küçük numara önce)
        ParkingSlot slot = availableSlots.get(0);
        slot.setStatus(SlotStatus.OCCUPIED);   // Slot'u dolu işaretle
        slotRepository.save(slot);              // DB'ye yaz (UPDATE)

        // 4. Benzersiz fiş numarası oluştur: PKT-20240517-00001
        String ticketNumber = String.format("PKT-%s-%05d",
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")),
                ticketCounter.getAndIncrement());

        // 5. Yeni ticket oluştur ve kaydet
        ParkingTicket ticket = new ParkingTicket(ticketNumber, plateNumber, vehicleType, slot);
        return ticketRepository.save(ticket);   // INSERT → ID otomatik atar
    }

    // ── Araç Çıkışı ──────────────────────────────────────────────────────────

    public ParkingTicket exitVehicle(String plateNumber) {
        // Aktif fişi bul
        ParkingTicket ticket = ticketRepository
                .findByPlateNumberAndExitTimeIsNull(plateNumber)
                .orElseThrow(() -> new ParkingException(
                        "'" + plateNumber + "' plakalı aktif park fişi bulunamadı", 404));

        // Çıkış zamanını kaydet
        ticket.setExitTime(LocalDateTime.now());

        // Ücreti hesapla
        BigDecimal fee = ticket.calculateFee(hourlyRate, gracePeriodMinutes, dailyMax);
        ticket.setFee(fee);
        ticket.setPaid(true);   // Demo: ödeme otomatik

        // Slot'u serbest bırak
        ParkingSlot slot = ticket.getSlot();
        slot.setStatus(SlotStatus.AVAILABLE);
        slotRepository.save(slot);

        return ticketRepository.save(ticket);
    }

    // ── Sorgular ─────────────────────────────────────────────────────────────

    /*
     * @Transactional(readOnly = true):
     * - DB'de write lock almaz → okuma performansı artar
     * - Yanlışlıkla save() çağrılsa da etki etmez
     * - Sadece SELECT işlemi yapacaksan MUTLAKA readOnly = true ekle
     */
    @Transactional(readOnly = true)
    public List<ParkingSlot> getAvailableSlots() {
        return slotRepository.findByStatus(SlotStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<ParkingTicket> getActiveTickets() {
        return ticketRepository.findByExitTimeIsNull();
    }

    @Transactional(readOnly = true)
    public List<ParkingTicket> getVehicleHistory(String plateNumber) {
        return ticketRepository.findByPlateNumberOrderByEntryTimeDesc(plateNumber);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard() {
        long totalSlots = slotRepository.count();
        long availableSlots = slotRepository.countByStatus(SlotStatus.AVAILABLE);
        long occupiedSlots = slotRepository.countByStatus(SlotStatus.OCCUPIED);
        long activeVehicles = ticketRepository.findByExitTimeIsNull().size();

        // Bugünün geliri
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        BigDecimal todayRevenue = ticketRepository.getTotalRevenueFrom(todayStart);
        long todayEntries = ticketRepository.countTodayEntries(todayStart);

        // Map.of() — Java 9+, immutable map (en fazla 10 eleman)
        Map<String, Object> dashboard = new HashMap<>();
        dashboard.put("totalSlots", totalSlots);
        dashboard.put("availableSlots", availableSlots);
        dashboard.put("occupiedSlots", occupiedSlots);
        dashboard.put("occupancyRate",
                totalSlots > 0 ? Math.round((double) occupiedSlots / totalSlots * 100) + "%" : "0%");
        dashboard.put("activeVehicles", activeVehicles);
        dashboard.put("todayEntries", todayEntries);
        dashboard.put("todayRevenue", todayRevenue != null ? todayRevenue : BigDecimal.ZERO);
        return dashboard;
    }

    // Slot'u bakıma al / bakımdan çıkar
    public ParkingSlot setSlotMaintenance(int slotNumber, boolean maintenance) {
        ParkingSlot slot = slotRepository.findBySlotNumber(slotNumber)
                .orElseThrow(() -> new ParkingException("Slot bulunamadı: " + slotNumber, 404));

        // Dolu slot bakıma alınamaz
        if (maintenance && slot.getStatus() == SlotStatus.OCCUPIED) {
            throw new ParkingException("Dolu slot bakıma alınamaz", 400);
        }

        slot.setStatus(maintenance ? SlotStatus.MAINTENANCE : SlotStatus.AVAILABLE);
        return slotRepository.save(slot);
    }
}
