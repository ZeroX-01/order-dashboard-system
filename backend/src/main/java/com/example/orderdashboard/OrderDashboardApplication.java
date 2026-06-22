package com.example.orderdashboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OrderDashboardApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderDashboardApplication.class, args);
    }
}
