package com.shopingmall.application.product;

import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.service.ProductDomainService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductQueryService {

    private final ProductDomainService productDomainService;

    @Transactional(readOnly = true)
    public Product findProduct(Long productId) {
        // 애플리케이션 계층은 유스케이스 단위로 도메인 서비스를 호출해 조회 흐름을 조합한다.
        return productDomainService.getProduct(productId);
    }

    @Transactional(readOnly = true)
    public List<Product> findProducts() {
        // 화면/API 계층이 직접 저장소를 다루지 않도록 애플리케이션 서비스에서 조회를 위임한다.
        return productDomainService.getProducts();
    }
}
