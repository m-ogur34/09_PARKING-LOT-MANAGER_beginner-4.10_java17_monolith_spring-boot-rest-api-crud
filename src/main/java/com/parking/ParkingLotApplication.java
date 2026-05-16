package com.parking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot Uygulaması — Giriş Noktası
 *
 * @SpringBootApplication üç annotation'ın birleşimidir:
 *
 * 1. @Configuration:
 *    Bu sınıf @Bean tanımları içerebilir
 *
 * 2. @EnableAutoConfiguration:
 *    Spring Boot'un sihri burada!
 *    Classpath'teki bağımlılıklara göre otomatik konfigürasyon yapar:
 *    - spring-boot-starter-web var → Tomcat başlat, Spring MVC kur
 *    - spring-boot-starter-data-jpa var → Hibernate kur, DataSource oluştur
 *    - h2 jar var → H2 DataSource otomatik konfigüre et
 *
 * 3. @ComponentScan:
 *    com.parking paketini ve alt paketlerini tara
 *    @Component, @Service, @Repository, @Controller gibi annotation'lı
 *    sınıfları otomatik Spring bean'i olarak kaydet
 */
@SpringBootApplication
public class ParkingLotApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParkingLotApplication.class, args);
        /*
         * SpringApplication.run():
         * 1. IoC Container (ApplicationContext) oluşturur
         * 2. Tüm bean'leri tarar ve oluşturur
         * 3. Embedded Tomcat başlatır (port 8080)
         * 4. CommandLineRunner'ları çalıştırır
         * 5. Application ready!
         */
    }
}
