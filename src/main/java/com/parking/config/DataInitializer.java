package com.parking.config;

import com.parking.model.ParkingSlot;
import com.parking.model.VehicleType;
import com.parking.repository.ParkingSlotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Başlangıç Verisi (Seed Data)
 *
 * CommandLineRunner:
 *   - Uygulama başladıktan sonra otomatik çalışır
 *   - DB'yi başlangıç verileriyle doldurur
 *   - Test ve demo için idealdir
 *   - Alternatif: data.sql dosyası (resources klasörü)
 *
 * @Configuration + @Bean:
 *   - @Configuration → Spring bu sınıfı bean tanımları için tarar
 *   - @Bean → metodun döndürdüğü nesneyi Spring IoC container'a ekler
 *   - CommandLineRunner bean'i → Spring otomatik run() metodunu çağırır
 */
@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initParkingSlots(ParkingSlotRepository repository) {
        return args -> {
            // Zaten veri varsa tekrar ekleme
            if (repository.count() > 0) return;

            List<ParkingSlot> slots = new ArrayList<>();

            // Zemin kat (Kat 0): 20 slot — karışık
            for (int i = 1; i <= 10; i++) {
                ParkingSlot slot = new ParkingSlot(i, 0, null); // null = herkese açık
                slots.add(slot);
            }
            // Motosiklet slotları (zemin kat)
            for (int i = 11; i <= 15; i++) {
                ParkingSlot slot = new ParkingSlot(i, 0, VehicleType.MOTORCYCLE);
                slots.add(slot);
            }
            // Kamyon slotları (zemin kat)
            for (int i = 16; i <= 20; i++) {
                ParkingSlot slot = new ParkingSlot(i, 0, VehicleType.TRUCK);
                slots.add(slot);
            }

            // 1. Kat: 20 otomobil slotu
            for (int i = 21; i <= 40; i++) {
                ParkingSlot slot = new ParkingSlot(i, 1, VehicleType.CAR);
                slots.add(slot);
            }

            // 2. Kat: 10 VIP slot
            for (int i = 41; i <= 50; i++) {
                ParkingSlot slot = new ParkingSlot(i, 2, null);
                slot.setVip(true);
                slots.add(slot);
            }

            // saveAll: tek seferde batch INSERT → N ayrı INSERT'ten çok daha hızlı
            repository.saveAll(slots);
            System.out.printf("%nOtopark başlatıldı: %d slot oluşturuldu.%n", slots.size());
        };
    }
}
