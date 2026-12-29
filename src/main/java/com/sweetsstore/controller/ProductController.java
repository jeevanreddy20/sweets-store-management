package com.sweetsstore.controller;

import com.sweetsstore.dto.ProductRequestDto;
import com.sweetsstore.dto.ProductResponseDto;
import com.sweetsstore.dto.StockAdjustmentRequestDto;
import com.sweetsstore.exception.InsufficientStockException;
import com.sweetsstore.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @PostMapping("/create")
    public ProductResponseDto create(@Valid @RequestBody ProductRequestDto request) {
        return service.saveProduct(request);
    }

    @GetMapping("/{id}")
    public ProductResponseDto getById(@PathVariable Long id) throws Exception {
        return service.getById(id);
    }

    @PatchMapping("update/{id}")
    public ResponseEntity<ProductResponseDto> updateProduct(@PathVariable long id, @Valid @RequestBody ProductRequestDto product) throws Exception {
        return ResponseEntity.ok().body(service.updateProduct(id,product));
    }

    @DeleteMapping("delete/{id}")
    public ResponseEntity<String> deleteProduct(@PathVariable long id) throws Exception{
        return ResponseEntity.ok().body(service.deleteProduct(id));
    }

    @PatchMapping("/{id}/stock/deduct")
    public ResponseEntity<ProductResponseDto> deductStock(@PathVariable Long id, @Valid @RequestBody StockAdjustmentRequestDto request) throws InsufficientStockException {
        return ResponseEntity.ok().body(service.deductStock(id, request));
    }

    @PatchMapping("/{id}/stock/add")
    public ResponseEntity<ProductResponseDto> addStock(@PathVariable Long id, @Valid @RequestBody StockAdjustmentRequestDto request){
        return ResponseEntity.ok().body(service.addStock(id,request));
    }

    @GetMapping
    public List<ProductResponseDto> getAll() {
        return service.getAll();
    }

    @GetMapping("/low-stock/{threshold}")
    public List<ProductResponseDto> lowStockAlert(@PathVariable Integer threshold) {
        return service.getLowStockProducts(threshold);
    }
    @Operation(
            summary = "Search products by name",
            description = "Returns products whose names contain the search term, ignoring case."
    )
    @GetMapping("/search")
    public ResponseEntity<List<ProductResponseDto> >productSearch(@RequestParam String name){
        return ResponseEntity.status(HttpStatus.OK).body(service.searchProducts(name));
    }

    @GetMapping("/filter/price")
    public ResponseEntity<List<ProductResponseDto>> productSearchByPrice(@RequestParam Double min, @RequestParam Double max){
        return ResponseEntity.status(HttpStatus.OK).body(service.searchProductByPriceRange(min, max));
    }

    @GetMapping("/availableStocks")
    public ResponseEntity<List<ProductResponseDto>>availableStocks(@RequestParam Boolean check){
        return ResponseEntity.status(HttpStatus.OK).body(service.availableStocks(check));
    }
    @GetMapping("/paginated")
    public ResponseEntity<Page<ProductResponseDto>> getPaginatedProducts(@RequestParam int page, @RequestParam int size){
        return ResponseEntity.status(HttpStatus.OK).body(service.getPaginatedProducts(page, size));
    }

}