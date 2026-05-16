package com.parking.model;

/**
 * ENUM (Sabit Değerler Kümesi):
 *
 * enum neden kullanılır?
 *   - String ile yazarsak: "MOTORCYCLE", "MOTORCYCLE " (boşluk hata!) gibi sorunlar çıkar
 *   - int ile yazarsak: 1, 2, 3 - anlamsız, bakımı zor
 *   - enum: tip güvenli, IDE otomatik tamamlama, switch ile kullanım kolay
 *
 * Java'da enum aslında bir class'tır:
 *   - Her sabit bir enum instance'ıdır
 *   - Alan (field) ve metod eklenebilir
 *   - implements interface yapabilir
 *
 * Örnek: VehicleType.MOTORCYCLE.getSlotMultiplier() → 0.5
 */
public enum VehicleType {

    /*
     * Sabitler: isim + constructor parametreleri
     * Her sabit kendi slot_multiplier ve displayName değerini taşır
     */
    MOTORCYCLE("Motosiklet", 0.5, 5.0),
    //                        ^^^  ^^^
    //                        |    Saatlik ücret (TL)
    //                        Slot çarpanı (1 slot'un yarısı)

    CAR("Otomobil", 1.0, 15.0),

    VAN("Minibüs", 1.5, 20.0),

    TRUCK("Kamyon", 2.0, 30.0);

    // enum'daki her instance'ın taşıdığı veriler
    private final String displayName;
    private final double slotMultiplier;  // Kaç slot kapladığını belirler
    private final double hourlyRate;      // Bu araç tipi için saatlik ücret

    // Enum constructor — dışarıdan çağrılamaz (private zorunlu değil ama örtük private)
    VehicleType(String displayName, double slotMultiplier, double hourlyRate) {
        this.displayName = displayName;
        this.slotMultiplier = slotMultiplier;
        this.hourlyRate = hourlyRate;
    }

    // Getter'lar — enum'dan değerlere erişim
    public String getDisplayName() { return displayName; }
    public double getSlotMultiplier() { return slotMultiplier; }
    public double getHourlyRate() { return hourlyRate; }
}
