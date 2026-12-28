package com.sweetsstore.repository;

import com.sweetsstore.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order,Long> {

    List<Order> findByOrderDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    List<Order> findByOrderDateGreaterThanEqualAndOrderDateLessThan(LocalDateTime startDateTime, LocalDateTime endDateTime);
}
