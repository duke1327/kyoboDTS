package org.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // 만료된 리프레시 토큰 정리 작업(RefreshTokenService.deleteExpired)
public class DemoApplication {
    public static void main(String[] args) {
        System.out.println(DemoApplication.class.componentType() );
        SpringApplication.run(DemoApplication.class, args);
    }
}
