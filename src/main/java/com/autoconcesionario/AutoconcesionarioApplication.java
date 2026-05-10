package com.autoconcesionario;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AutoconcesionarioApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutoconcesionarioApplication.class, args);
    }
}