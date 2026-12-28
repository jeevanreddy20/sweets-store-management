package com.sweetsstore.service;

import com.sweetsstore.dto.ProductRequestDto;
import com.sweetsstore.dto.ProductResponseDto;
import com.sweetsstore.dto.StockAdjustmentRequestDto;
import com.sweetsstore.entity.Product;
import com.sweetsstore.exception.InsufficientStockException;
import com.sweetsstore.exception.ProductNotFoundException;
import com.sweetsstore.mapper.ProductMapper;
import com.sweetsstore.repository.ProductRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductService(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public ProductResponseDto saveProduct(ProductRequestDto request) {

        Product product = mapper.toEntity(request);

        Product savedProduct = repository.save(product);

        return mapper.toResponseDto(savedProduct);
    }

    public ProductResponseDto getById(long id) throws Exception {
        Optional<Product> product = repository.findById(id);
        if(product.isPresent()){
            Product productInfo = product.get();
            return mapper.toResponseDto(productInfo);
        }else{
            throw new ProductNotFoundException("Id not found..! please check the product ID");
        }
    }

    public ProductResponseDto updateProduct(Long id, ProductRequestDto prod) throws Exception {
        Optional<Product> existingProduct = repository.findById(id);
        if(existingProduct.isPresent()){
            Product p1 = existingProduct.get();
            p1.setPrice(prod.getPrice());
            p1.setQuantity(prod.getQuantity());
            p1.setName(prod.getName());
            Product updatedProduct =repository.save(p1);

            return  mapper.toResponseDto(updatedProduct);
        }
        else{
            throw new ProductNotFoundException("product Id not found...!");
        }
    }

    public ProductResponseDto addStock(Long id, StockAdjustmentRequestDto request) throws ProductNotFoundException {
        if(request == null|| request.getQuantity() == null || request.getQuantity() <= 0){
            throw new IllegalArgumentException("Stock adjustment quantity must be greater than zero");
        }
        Optional<Product> product = repository.findById(id);
        if (product.isEmpty()){
            throw new ProductNotFoundException("product not found");
        }else{
            Product productdetails = product.get();
            int updatedQuantity;

            try {
                updatedQuantity = Math.addExact(
                        productdetails.getQuantity(),
                        request.getQuantity()
                );
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException(
                        "Stock quantity exceeds the supported limit", ex
                );
            }
            productdetails.setQuantity(updatedQuantity);
           return mapper.toResponseDto(repository.save(productdetails));
        }
    }

    public ProductResponseDto deductStock(
            Long id,
            StockAdjustmentRequestDto request) throws InsufficientStockException {
        if (request == null || request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new IllegalArgumentException("Stock adjustment quantity must be greater than zero");
        }
        Optional<Product> product = repository.findById(id);
        if(product.isEmpty()){
            throw new ProductNotFoundException("Product not found");
        }
        else{
            Product productDetails = product.get();
            if(request.getQuantity() > productDetails.getQuantity()){
                throw new InsufficientStockException("Quantity is greater then present quantity");
            }
            else {
                int updatedQuantity = productDetails.getQuantity()- request.getQuantity();
                productDetails.setQuantity(updatedQuantity);
            }
            return mapper.toResponseDto(repository.save(productDetails));
        }

    }

    public List<ProductResponseDto> getLowStockProducts(Integer threshold) {

        if (threshold == null || threshold < 0) {
            throw new IllegalArgumentException("Threshold must be zero or greater");
        }

        List<ProductResponseDto> list = repository
                .findByQuantityLessThanEqual(threshold)
                .stream()
                .map(mapper::toResponseDto)
                .toList();
        return list;
    }


    public String deleteProduct(long id)throws RuntimeException{
        Optional<Product> prod = repository.findById(id);
        if(prod.isPresent()){
            repository.deleteById(id);
            return "product has been deleted";
        }
        else{
            throw new ProductNotFoundException("Id not present, Please check you  product ID");
        }
    }

    public List<ProductResponseDto> getAll() {
        return repository.findAll()
                .stream()
                .map(mapper::toResponseDto)
                .toList();
    }

    public List<ProductResponseDto> searchProducts(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty");
        }
        List<Product> products = repository.searchProductsByName(name);
        List<ProductResponseDto> responseList = new ArrayList<>();
        for(Product product :products){
            ProductResponseDto dto = new ProductResponseDto();
            dto.setId(product.getId());
            dto.setName(product.getName());
            dto.setPrice(product.getPrice());
            dto.setQuantity(product.getQuantity());
            responseList.add(dto);
        }
        return responseList;
    }

    public List<ProductResponseDto> searchProductByPriceRange(Double min, Double max){
        if (min == null || max == null) {
            throw new IllegalArgumentException("Minimum and maximum prices are required");
        }

        if (!Double.isFinite(min) || !Double.isFinite(max)
                || min < 0 || max < 0 || min > max) {
            throw new IllegalArgumentException("Invalid price range");
        }
        List<Product> products = repository.searchProductByPriceRange(min, max);

        List<ProductResponseDto> productList = new ArrayList<>();
        for(Product product : products){
            ProductResponseDto dto = new ProductResponseDto();
            dto.setId(product.getId());
            dto.setName(product.getName());
            dto.setQuantity(product.getQuantity());
            dto.setPrice(product.getPrice());
            productList.add(dto);
        }
        return productList;
    }

    public List<ProductResponseDto> availableStocks(Boolean check){

        if (check == null) {
            throw new IllegalArgumentException("Stock availability is required");
        }
        List<Product> products = repository.availableStock(check);

        List<ProductResponseDto> productList = new ArrayList<>();
        for(Product product : products){
            ProductResponseDto dto = new ProductResponseDto();
            dto.setId(product.getId());
            dto.setName(product.getName());
            dto.setQuantity(product.getQuantity());
            dto.setPrice(product.getPrice());
            productList.add(dto);
        }
        return productList;
    }

    public Page<ProductResponseDto> getPaginatedProducts(int page, int size) {
        if (page < 0 || size <= 0) {
            throw new IllegalArgumentException("Page must be zero or greater, and size must be at least 1");
        }

        Pageable pageable = PageRequest.of(page,size, Sort.by("name").descending());

        Page<Product> productPage = repository.findAll(pageable);

        List<ProductResponseDto> products = new ArrayList<>();

        for(Product product : productPage){
            ProductResponseDto dto = new ProductResponseDto();
            dto.setId(product.getId());
            dto.setName(product.getName());
            dto.setPrice(product.getPrice());
            dto.setQuantity(product.getQuantity());
            products.add(dto);
        }
        Page<ProductResponseDto> responsePage = new PageImpl<>(
                products,
                pageable,
                productPage.getTotalElements()
        );

        return responsePage;

    }

}