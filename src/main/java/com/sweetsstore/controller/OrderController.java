package com.sweetsstore.controller;

import com.sweetsstore.dto.DailySalesReportDTO;
import com.sweetsstore.dto.OrderRequestDTO;
import com.sweetsstore.dto.OrderResponseDTO;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final com.sweetsstore.service.OrderService orderService;

    public OrderController(com.sweetsstore.service.OrderService orderService) {
        this.orderService = orderService;
    }


    @PostMapping("/create/order")
    public ResponseEntity<OrderResponseDTO> order(@Valid @RequestBody OrderRequestDTO request){
        OrderResponseDTO orderResponseDTO  = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderResponseDTO);
    }

    @GetMapping("/history")
    public ResponseEntity<Page<OrderResponseDTO>> getOrdersHistory(@RequestParam int page, @RequestParam int size){
        return ResponseEntity.status(HttpStatus.OK).body(orderService.getOrdersHistory(page,size));
    }

    @GetMapping("/reports")
    public ResponseEntity<List<DailySalesReportDTO>> dailyReports(@RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate startDate, @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate endDate){
       return ResponseEntity.status(HttpStatus.OK).body(orderService.getDailySalesReport(startDate,endDate));
    }

}
