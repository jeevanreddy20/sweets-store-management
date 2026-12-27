package com.sweetystore.controller;

import com.sweetystore.dto.OrderRequestDTO;
import com.sweetystore.dto.OrderResponseDTO;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final com.sweetystore.service.OrderService orderService;

    public OrderController(com.sweetystore.service.OrderService orderService) {
        this.orderService = orderService;
    }


    @PostMapping("/create/order")
    public ResponseEntity<OrderResponseDTO> order(@Valid @RequestBody OrderRequestDTO request){
        OrderResponseDTO orderResponseDTO  = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderResponseDTO);
    }

    @GetMapping("history")
    public ResponseEntity<Page<OrderResponseDTO>> getOrdersHistory(@RequestParam int page, @RequestParam int size){
        return ResponseEntity.status(HttpStatus.OK).body(orderService.getOrdersHistory(page,size));
    }

}
