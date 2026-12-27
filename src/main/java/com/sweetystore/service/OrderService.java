package com.sweetystore.service;

import com.sweetystore.dto.OrderItemRequestDTO;
import com.sweetystore.dto.OrderRequestDTO;
import com.sweetystore.dto.OrderResponseDTO;
import com.sweetystore.entity.Product;
import com.sweetystore.entity.Order;
import com.sweetystore.entity.OrderItem;
import com.sweetystore.exception.InsufficientStockException;
import com.sweetystore.exception.ProductNotFoundException;
import com.sweetystore.repository.ProductRepository;
import com.sweetystore.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class OrderService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }
    @Transactional
    public OrderResponseDTO createOrder(OrderRequestDTO orderRequestDTO){

        log.info("order creation started");

        if(orderRequestDTO == null || orderRequestDTO.getItems() == null || orderRequestDTO.getItems().isEmpty()){
            throw new IllegalArgumentException("request or requested items should not be null");
        }

        Order order = new Order();
        order.setCustomerName(orderRequestDTO.getCustomerName());
        order.setOrderDate(LocalDateTime.now());

        BigDecimal totalAmount = BigDecimal.ZERO;
        Set<Long> productIds = new HashSet<>();
        for(OrderItemRequestDTO item : orderRequestDTO.getItems()){
            Long productId = item.getProductId();
            Integer quantity = item.getQuantity();
            if(!productIds.add(productId)){
                throw new IllegalArgumentException("Duplicate product in order");
            }
            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero");
            }
            Product product = productRepository.findById(productId).orElseThrow(()
                    -> new ProductNotFoundException("Product not found"));
            log.debug("Processing product ID: {}", productId);
            Integer availableStock = product.getQuantity();
            if(quantity > availableStock){
                log.warn(
                        "Insufficient stock for product ID: {}. Requested: {}, Available: {}",
                        productId,
                        quantity,
                        availableStock
                );
                throw new InsufficientStockException("requested quantity exceeds available stock");
            }
            Integer remainingStock = availableStock - quantity;
            BigDecimal price = BigDecimal.valueOf(product.getPrice());

            product.setQuantity(remainingStock);
            productRepository.save(product);
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(product);
            orderItem.setQuantity(quantity);
            orderItem.setUnitPrice(price);
            orderItem.setSubtotal(price.multiply(BigDecimal.valueOf(quantity)));
            order.addItem(orderItem);
            totalAmount = totalAmount.add(orderItem.getSubtotal());
        }
        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);
        log.info("order created successfully with ID: {}", savedOrder.getId());
        OrderResponseDTO orderResponseDTO = new OrderResponseDTO();
        orderResponseDTO.setCustomerName(order.getCustomerName());
        orderResponseDTO.setId(savedOrder.getId());
        orderResponseDTO.setOrderDate(order.getOrderDate());
        orderResponseDTO.setTotalAmount(order.getTotalAmount());
        return orderResponseDTO;

    }

    public Page<OrderResponseDTO> getOrdersHistory(int page, int size) {
        if (page < 0 || size <= 0) {
            throw new IllegalArgumentException("Page must be zero or greater, and size must be at least 1");
        }
        Pageable pageable = PageRequest.of(page,size, Sort.by("orderDate").descending());

        Page<Order> orderPage = orderRepository.findAll(pageable);

        List<OrderResponseDTO> dtoList = new ArrayList<>();

        for(Order order : orderPage.getContent()){
            OrderResponseDTO dto = new OrderResponseDTO();
            dto.setCustomerName(order.getCustomerName());
            dto.setOrderDate(order.getOrderDate());
            dto.setId(order.getId());
            dto.setTotalAmount(order.getTotalAmount());
            dtoList.add(dto);
        }
        Page<OrderResponseDTO> responsePage = new PageImpl<>(
                dtoList,
                pageable,
                orderPage.getTotalElements()
        );
        return responsePage;

    }
}
