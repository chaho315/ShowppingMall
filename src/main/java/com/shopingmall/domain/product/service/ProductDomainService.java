package com.shopingmall.domain.product.service;

import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.repository.ProductRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductDomainService {

    private final ProductRepository productRepository;

    @Transactional
    public Product registerProduct(String name, Integer price, Integer stockQuantity) {
        // 관리자 등록 요청 전에 상품명/가격/재고의 최소 정책을 검증해 데이터 품질을 보장한다.
        validateProductInput(name, price, stockQuantity);

        Product product = Product.create(name.trim(), price, stockQuantity);
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(Long productId, String name, Integer price, Integer stockQuantity) {
        // 수정 대상 조회 후 동일한 규칙을 재검증해 등록/수정 사이의 정책 불일치를 방지한다.
        Product product = getProduct(productId);
        validateProductInput(name, price, stockQuantity);
        product.updateInfo(name.trim(), price, stockQuantity);
        return product;
    }

    @Transactional
    public void deleteProduct(Long productId) {
        // 존재하지 않는 상품 삭제 요청은 사용자 실수일 가능성이 높으므로 조회 단계에서 예외로 명확히 응답한다.
        Product product = getProduct(productId);
        productRepository.delete(product);
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long productId) {
        // 조회 요청 시 식별자가 없으면 의미 있는 조회가 불가능하므로 즉시 요청 오류로 처리한다.
        if (productId == null) {
            throw new BadRequestException("상품 ID는 필수입니다.");
        }

        // 저장소 조회 결과가 비어 있으면 404 성격의 도메인 예외를 던져 상위 계층에서 일관되게 처리한다.
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("요청한 상품을 찾을 수 없습니다."));
    }

    @Transactional(readOnly = true)
    public List<Product> getProducts() {
        // 목록 조회는 별도의 입력 파라미터가 없으므로 저장소에서 전체 데이터를 읽어 반환한다.
        return productRepository.findAll();
    }

    @Transactional
    public Product processOrderItem(Long productId, Integer quantity) {
        // 주문 생성 시 상품 재고 차감과 판매량 증가를 하나의 도메인 메서드에서 일관되게 처리한다.
        Product product = getProduct(productId);
        try {
            product.applyOrder(quantity);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
        return product;
    }

    private void validateProductInput(String name, Integer price, Integer stockQuantity) {
        if (name == null || name.isBlank()) {
            throw new BadRequestException("상품명은 필수 입력값입니다.");
        }
        if (price == null || price <= 0) {
            throw new BadRequestException("상품 가격은 0보다 커야 합니다.");
        }
        if (stockQuantity == null || stockQuantity < 0) {
            throw new BadRequestException("재고는 0 이상이어야 합니다.");
        }
    }
}
