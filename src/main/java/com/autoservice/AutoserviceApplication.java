package com.autoservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class AutoserviceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AutoserviceApplication.class, args);
    }
}
