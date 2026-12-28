package it.acquario.api;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AcquarioApplication {

    public static void main(String[] args) {
        SpringApplication.run(AcquarioApplication.class, args);
    }

    @Bean
    Clock orologio() {
        return Clock.systemUTC();
    }
}
