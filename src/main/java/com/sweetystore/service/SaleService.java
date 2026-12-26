package com.sweetystore.service;

import com.sweetystore.dto.SaleItemRequestDTO;
import com.sweetystore.dto.SaleRequestDTO;
import com.sweetystore.dto.SaleResponseDTO;
import com.sweetystore.entity.Product;
import com.sweetystore.entity.Sale;
import com.sweetystore.entity.SaleItem;
import com.sweetystore.exception.InsufficientStockException;
import com.sweetystore.exception.ProductNotFoundException;
import com.sweetystore.repository.ProductRepository;
import com.sweetystore.repository.SaleRepository;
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
public class SaleService {

    private static final Logger log =
            LoggerFactory.getLogger(SaleService.class);

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;

    public SaleService(SaleRepository saleRepository, ProductRepository productRepository) {
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
    }
    @Transactional
    public SaleResponseDTO createSale(SaleRequestDTO saleRequestDTO){

        log.info("Sale creation started");

        if(saleRequestDTO == null || saleRequestDTO.getItems() == null || saleRequestDTO.getItems().isEmpty()){
            throw new IllegalArgumentException("request or requested items should not be null");
        }

        Sale sale = new Sale();
        sale.setCustomerName(saleRequestDTO.getCustomerName());
        sale.setSaleDate(LocalDateTime.now());

        BigDecimal totalAmount = BigDecimal.ZERO;
        Set<Long> productIds = new HashSet<>();
        for(SaleItemRequestDTO item : saleRequestDTO.getItems()){
            Long productId = item.getProductId();
            Integer quantity = item.getQuantity();
            if(!productIds.add(productId)){
                throw new IllegalArgumentException("Duplicate product in sale");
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
            SaleItem saleItem = new SaleItem();
            saleItem.setProduct(product);
            saleItem.setQuantity(quantity);
            saleItem.setUnitPrice(price);
            saleItem.setSubtotal(price.multiply(BigDecimal.valueOf(quantity)));
            sale.addItem(saleItem);
            totalAmount = totalAmount.add(saleItem.getSubtotal());
        }
        sale.setTotalAmount(totalAmount);
        Sale savedSale = saleRepository.save(sale);
        log.info("Sale created successfully with ID: {}", savedSale.getId());
        SaleResponseDTO saleResponseDTO = new SaleResponseDTO();
        saleResponseDTO.setCustomerName(sale.getCustomerName());
        saleResponseDTO.setId(savedSale.getId());
        saleResponseDTO.setSaleDate(sale.getSaleDate());
        saleResponseDTO.setTotalAmount(sale.getTotalAmount());
        return saleResponseDTO;

    }

    public Page<SaleResponseDTO> getSalesHistory(int page, int size) {
        if (page < 0 || size <= 0) {
            throw new IllegalArgumentException("Page must be zero or greater, and size must be at least 1");
        }
        Pageable pageable = PageRequest.of(page,size, Sort.by("saleDate").descending());

        Page<Sale> salePage = saleRepository.findAll(pageable);

        List<SaleResponseDTO> dtoList = new ArrayList<>();

        for(Sale sale : salePage.getContent()){
            SaleResponseDTO dto = new SaleResponseDTO();
            dto.setCustomerName(sale.getCustomerName());
            dto.setSaleDate(sale.getSaleDate());
            dto.setId(sale.getId());
            dto.setTotalAmount(sale.getTotalAmount());
            dtoList.add(dto);
        }
        Page<SaleResponseDTO> responsePage = new PageImpl<>(
                dtoList,
                pageable,
                salePage.getTotalElements()
        );
        return responsePage;

    }
}
