package com.vayukavach;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VayuKavachApplication {

    public static void main(String[] args) {
        SpringApplication.run(VayuKavachApplication.class, args);
    }
}
