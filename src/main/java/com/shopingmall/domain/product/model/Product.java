package com.shopingmall.domain.product.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "products")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Integer price;

    @Column(nullable = false)
    private Integer stockQuantity;

    @Column(nullable = false)
    private Integer soldQuantity;

    private String imageUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Product(String name, Integer price, Integer stockQuantity) {
        this.name = name;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.soldQuantity = 0;
    }

    public Product(String name, Integer price, Integer stockQuantity, String imageUrl, String description) {
        this.name = name;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.imageUrl = imageUrl;
        this.description = description;
        this.soldQuantity = 0;
    }

    public static Product create(String name, Integer price, Integer stockQuantity) {
        return new Product(name, price, stockQuantity);
    }

    public void updateInfo(String newName, Integer newPrice, Integer newStockQuantity) {
        this.name = newName;
        this.price = newPrice;
        this.stockQuantity = newStockQuantity;
    }

    public void applyOrder(Integer orderQuantity) {
        if (orderQuantity == null || orderQuantity <= 0) {
            throw new IllegalArgumentException("주문 수량은 1개 이상이어야 합니다.");
        }
        if (stockQuantity < orderQuantity) {
            throw new IllegalArgumentException("재고가 부족합니다.");
        }

        this.stockQuantity -= orderQuantity;
        this.soldQuantity += orderQuantity;
    }
}
