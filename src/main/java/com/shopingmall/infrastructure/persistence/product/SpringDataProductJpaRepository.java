package com.shopingmall.infrastructure.persistence.product;

import com.shopingmall.domain.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProductJpaRepository extends JpaRepository<Product, Long> {
}
