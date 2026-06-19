package com.example.orderdashboard.repository;

import com.example.orderdashboard.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    boolean existsByOrderId(String orderId);

    long count();

    long countByStatus(String status);

    List<Order> findByOrderTimeBetween(LocalDateTime start, LocalDateTime end);
}
