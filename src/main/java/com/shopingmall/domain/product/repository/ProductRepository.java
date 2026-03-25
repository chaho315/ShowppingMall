package com.shopingmall.domain.product.repository;

import com.shopingmall.domain.product.model.Product;
import java.util.List;
import java.util.Optional;

public interface ProductRepository {

    Product save(Product product);

    Optional<Product> findById(Long id);

    List<Product> findAll();

    void delete(Product product);
    
    void deleteById(Long id);
}
