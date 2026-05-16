package com.parking.model;

/**
 * Park yeri durumu — enum ile state machine mantığı
 *
 * State geçişleri:
 *   AVAILABLE → OCCUPIED  (araç park etti)
 *   OCCUPIED  → AVAILABLE (araç çıktı)
 *   AVAILABLE → RESERVED  (önceden ayrıldı)
 *   RESERVED  → OCCUPIED  (rezervasyon kullanıldı)
 *   ANY       → MAINTENANCE (bakıma alındı)
 *   MAINTENANCE → AVAILABLE (bakım bitti)
 */
public enum SlotStatus {
    AVAILABLE("Boş"),
    OCCUPIED("Dolu"),
    RESERVED("Rezerve"),
    MAINTENANCE("Bakımda");

    private final String displayName;

    SlotStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}
