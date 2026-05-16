package com.parking;

import com.parking.exception.ParkingException;
import com.parking.model.ParkingSlot;
import com.parking.model.ParkingTicket;
import com.parking.model.SlotStatus;
import com.parking.model.VehicleType;
import com.parking.repository.ParkingSlotRepository;
import com.parking.repository.ParkingTicketRepository;
import com.parking.service.ParkingService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Entegrasyon Testi — @SpringBootTest
 *
 * @SpringBootTest:
 *   Tam Spring context ayağa kalkar (gerçek bean'ler, gerçek H2 DB)
 *   Service → Repository → H2 zinciri gerçekten çalışır
 *
 * @Transactional:
 *   Her test metodundan sonra ROLLBACK → DB temiz kalır
 *   Testler birbirinden bağımsız (test izolasyonu)
 *
 * AssertJ (assertThat):
 *   JUnit'in assertTrue/assertEquals yerine okunabilir API
 *   assertThat(list).hasSize(3).extracting("status").contains("AVAILABLE")
 */
@SpringBootTest
@Transactional   // Her test sonrası DB rollback
class ParkingServiceTest {

    @Autowired
    ParkingService parkingService;

    @Autowired
    ParkingSlotRepository slotRepository;

    @Autowired
    ParkingTicketRepository ticketRepository;

    // Her testten önce çalışır — temiz ortam hazırla
    @BeforeEach
    void setUp() {
        ticketRepository.deleteAll();
        slotRepository.deleteAll();

        // Test için 5 slot ekle
        for (int i = 1; i <= 5; i++) {
            ParkingSlot slot = new ParkingSlot(i, 0, null); // herkese açık
            slotRepository.save(slot);
        }
    }

    @Test
    @DisplayName("Araç girişi: başarılı park")
    void parkVehicle_success() {
        // when
        ParkingTicket ticket = parkingService.parkVehicle("34ABC123", VehicleType.CAR);

        // then
        assertThat(ticket.getId()).isNotNull();           // ID atandı
        assertThat(ticket.getPlateNumber()).isEqualTo("34ABC123");
        assertThat(ticket.getExitTime()).isNull();         // Hâlâ parkta
        assertThat(ticket.getSlot().getStatus()).isEqualTo(SlotStatus.OCCUPIED); // Slot dolu
    }

    @Test
    @DisplayName("Aynı araç tekrar giremez → 409 Conflict")
    void parkVehicle_duplicatePlate_throws409() {
        // given
        parkingService.parkVehicle("34XYZ999", VehicleType.CAR);

        // when/then
        // assertThatThrownBy: exception fırlatılmasını test et
        assertThatThrownBy(() -> parkingService.parkVehicle("34XYZ999", VehicleType.CAR))
                .isInstanceOf(ParkingException.class)
                .hasMessageContaining("zaten parkta");
    }

    @Test
    @DisplayName("Araç çıkışı: ücret hesaplanır, slot serbest bırakılır")
    void exitVehicle_success() {
        // given
        ParkingTicket entered = parkingService.parkVehicle("06TT001", VehicleType.CAR);

        // when
        ParkingTicket exited = parkingService.exitVehicle("06TT001");

        // then
        assertThat(exited.getExitTime()).isNotNull();          // Çıkış zamanı set
        assertThat(exited.getFee()).isNotNull();               // Ücret hesaplandı
        assertThat(exited.getFee()).isGreaterThanOrEqualTo(java.math.BigDecimal.ZERO);
        assertThat(exited.getSlot().getStatus()).isEqualTo(SlotStatus.AVAILABLE); // Slot boş
    }

    @Test
    @DisplayName("Parkta olmayan araç çıkış yaparsa → 404")
    void exitVehicle_notFound_throws404() {
        assertThatThrownBy(() -> parkingService.exitVehicle("00YOLACIKMIS"))
                .isInstanceOf(ParkingException.class)
                .satisfies(ex -> assertThat(((ParkingException) ex).getStatusCode()).isEqualTo(404));
    }

    @Test
    @DisplayName("Boş slot listesi döner")
    void getAvailableSlots_returnsAll() {
        List<ParkingSlot> available = parkingService.getAvailableSlots();
        assertThat(available).hasSize(5);
        assertThat(available).allMatch(s -> s.getStatus() == SlotStatus.AVAILABLE);
    }

    @Test
    @DisplayName("Dashboard özet bilgilerini döner")
    void getDashboard_returnsStats() {
        parkingService.parkVehicle("34AA001", VehicleType.CAR);
        parkingService.parkVehicle("34AA002", VehicleType.CAR);

        var dashboard = parkingService.getDashboard();

        assertThat(dashboard).containsKey("totalSlots");
        assertThat(dashboard).containsKey("availableSlots");
        assertThat(dashboard).containsKey("occupancyRate");
        assertThat((Long) dashboard.get("totalSlots")).isEqualTo(5L);
    }

    @Test
    @DisplayName("Otopark dolduğunda 503 hatası")
    void parkVehicle_lotFull_throws503() {
        // 5 slotun tümünü doldur
        for (int i = 1; i <= 5; i++) {
            parkingService.parkVehicle("34FULL" + i, VehicleType.CAR);
        }

        // 6. araç giremez
        assertThatThrownBy(() -> parkingService.parkVehicle("34EXTRA1", VehicleType.CAR))
                .isInstanceOf(ParkingException.class)
                .satisfies(ex -> assertThat(((ParkingException) ex).getStatusCode()).isEqualTo(503));
    }
}
