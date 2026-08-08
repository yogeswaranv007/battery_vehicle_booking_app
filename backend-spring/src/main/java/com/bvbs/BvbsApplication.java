package com.bvbs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BvbsApplication {

    public static void main(String[] args) {
        SpringApplication.run(BvbsApplication.class, args);
    }
}
