package com.sweetsstore.service;

import com.sweetsstore.dto.DailySalesReportDTO;
import com.sweetsstore.dto.OrderItemRequestDTO;
import com.sweetsstore.dto.OrderRequestDTO;
import com.sweetsstore.dto.OrderResponseDTO;
import com.sweetsstore.entity.Product;
import com.sweetsstore.entity.Order;
import com.sweetsstore.entity.OrderItem;
import com.sweetsstore.exception.InsufficientStockException;
import com.sweetsstore.exception.ProductNotFoundException;
import com.sweetsstore.repository.ProductRepository;
import com.sweetsstore.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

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

    public List<DailySalesReportDTO> getDailySalesReport(LocalDate startDate, LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date should not be greater than end date");
        }

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        // Step 3: Retrieve orders within the date range
        List<Order> orders = orderRepository.findByOrderDateGreaterThanEqualAndOrderDateLessThan(startDateTime, endDateTime);
        log.info("Fetched {} orders between {} and {}", orders.size(), startDateTime, endDateTime);

        // Step 4: Create a map to group daily reports
        Map<LocalDate, DailySalesReportDTO> reportMap = new HashMap<>();

        // Step 5: Process each order
        for (Order order : orders) {

            LocalDate date = order.getOrderDate().toLocalDate();

            // Create a new report entry if the date doesn't exist
            if (!reportMap.containsKey(date)) {

                DailySalesReportDTO dto = new DailySalesReportDTO();

                dto.setDate(date);
                dto.setTotalOrders(0L);
                dto.setTotalRevenue(BigDecimal.ZERO);

                reportMap.put(date, dto);
            }

            // Retrieve the report for the current date
            DailySalesReportDTO dto = reportMap.get(date);

            // Increase the order count
            dto.setTotalOrders(dto.getTotalOrders() + 1);

            // Add the current order's amount to daily revenue
            dto.setTotalRevenue(
                    dto.getTotalRevenue().add(order.getTotalAmount())
            );
        }

        // Step 6: Convert map values into a list
        List<DailySalesReportDTO> reports =
                new ArrayList<>(reportMap.values());

        // Step 7: Sort reports by date
        reports.sort(Comparator.comparing(DailySalesReportDTO::getDate));

        // Step 8: Return daily reports
        return reports;
    }
}
