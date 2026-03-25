package com.shopingmall.application.product;

import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.service.ProductDomainService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminProductApplicationService {

    private final ProductDomainService productDomainService;

    @Transactional
    public Product createProduct(String name, Integer price, Integer stockQuantity) {
        // 관리자 상품 등록 요청을 도메인 정책 검증 로직으로 위임해 생성 규칙을 중앙화한다.
        return productDomainService.registerProduct(name, price, stockQuantity);
    }

    @Transactional
    public Product updateProduct(Long productId, String name, Integer price, Integer stockQuantity) {
        // 관리자 수정 요청은 대상 상품 식별 후 정책 재검증까지 동일한 흐름으로 처리한다.
        return productDomainService.updateProduct(productId, name, price, stockQuantity);
    }

    @Transactional
    public void deleteProduct(Long productId) {
        // 삭제는 복구 비용이 큰 작업이므로 도메인에서 존재 여부를 확인한 뒤 처리한다.
        productDomainService.deleteProduct(productId);
    }

    @Transactional(readOnly = true)
    public List<Product> getProducts() {
        // 관리자 화면에 필요한 전체 상품 목록과 판매량 정보를 조회한다.
        return productDomainService.getProducts();
    }
}
