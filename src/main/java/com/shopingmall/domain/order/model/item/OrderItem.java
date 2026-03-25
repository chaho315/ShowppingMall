package com.shopingmall.domain.order.model.item;

import com.shopingmall.domain.order.model.Order;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "order_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false, length = 100)
    private String productName;

    @Column(nullable = false)
    private Integer orderPrice;

    @Column(nullable = false)
    private Integer quantity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    private OrderItem(Long productId, String productName, Integer orderPrice, Integer quantity) {
        this.productId = productId;
        this.productName = productName;
        this.orderPrice = orderPrice;
        this.quantity = quantity;
    }

    public static OrderItem create(Long productId, String productName, Integer orderPrice, Integer quantity) {
        return new OrderItem(productId, productName, orderPrice, quantity);
    }

    public void attachOrder(Order order) {
        this.order = order;
    }
}
