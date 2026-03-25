package com.shopingmall.infrastructure.persistence.order;

import com.shopingmall.domain.order.model.Order;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataOrderJpaRepository extends JpaRepository<Order, Long> {

    List<Order> findByMemberId(Long memberId);
}
