package com.shopingmall.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shopingmall.domain.common.exception.BadRequestException;
import com.shopingmall.domain.common.exception.NotFoundException;
import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.repository.ProductRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@DisplayName("ProductDomainService 단위 테스트")
@ExtendWith(MockitoExtension.class)
public class ProductDomainServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductDomainService productDomainService;

    @BeforeEach
    public void setUp() {
        productDomainService = new ProductDomainService(productRepository);
    }

    // ============ registerProduct 테스트 ============

    @Test
    @DisplayName("상품 등록 성공 - 정상적인 입력 데이터로 새 상품이 저장된다")
    public void testRegisterProductSuccess() {
        // Given: 상품 정보
        String name = "티셔츠";
        Integer price = 30000;
        Integer stockQuantity = 100;

        Product savedProduct = Product.create(name, price, stockQuantity);
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        // When: 상품 등록
        Product result = productDomainService.registerProduct(name, price, stockQuantity);

        // Then: 상품이 저장되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo(name);
        assertThat(result.getPrice()).isEqualTo(price);
        assertThat(result.getStockQuantity()).isEqualTo(stockQuantity);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("상품 등록 실패 - 상품명이 비어있으면 예외 발생(400)")
    public void testRegisterProductFailedEmptyName() {
        // When & Then: 빈 상품명으로 요청
        assertThatThrownBy(() -> productDomainService.registerProduct("", 30000, 100))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("상품명은 필수 입력값");
    }

    @Test
    @DisplayName("상품 등록 실패 - 가격이 0 이하이면 예외 발생(400)")
    public void testRegisterProductFailedInvalidPrice() {
        // When & Then: 0 이하의 가격으로 요청
        assertThatThrownBy(() -> productDomainService.registerProduct("티셔츠", 0, 100))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("상품 가격은 0보다 커야");
    }

    @Test
    @DisplayName("상품 등록 실패 - 재고가 음수이면 예외 발생(400)")
    public void testRegisterProductFailedNegativeStock() {
        // When & Then: 음수 재고로 요청
        assertThatThrownBy(() -> productDomainService.registerProduct("티셔츠", 30000, -10))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("재고는 0 이상이어야");
    }

    @Test
    @DisplayName("상품 등록 실패 - 필수 입력값이 null이면 예외 발생(400)")
    public void testRegisterProductFailedNullInput() {
        // When & Then: null 입력
        assertThatThrownBy(() -> productDomainService.registerProduct(null, 30000, 100))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("상품명은 필수 입력값");
    }

    // ============ updateProduct 테스트 ============

    @Test
    @DisplayName("상품 수정 성공 - 새로운 정보로 상품이 업데이트된다")
    public void testUpdateProductSuccess() {
        // Given: 기존 상품과 수정 정보
        Long productId = 1L;
        Product product = Product.create("기존셔츠", 25000, 50);
        product = setProductId(product, productId);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        String newName = "새로운셔츠";
        Integer newPrice = 35000;
        Integer newStock = 200;

        // When: 상품 수정
        Product result = productDomainService.updateProduct(productId, newName, newPrice, newStock);

        // Then: 상품이 업데이트되어야 함
        assertThat(result.getName()).isEqualTo(newName);
        assertThat(result.getPrice()).isEqualTo(newPrice);
        assertThat(result.getStockQuantity()).isEqualTo(newStock);
    }

    @Test
    @DisplayName("상품 수정 실패 - 존재하지 않는 상품을 수정하려 하면 예외 발생(404)")
    public void testUpdateProductNotFound() {
        // Given: 존재하지 않는 상품 ID
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> productDomainService.updateProduct(
                999L, "셔츠", 30000, 100
        )).isInstanceOf(NotFoundException.class)
                .hasMessageContaining("요청한 상품을 찾을 수 없");
    }

    @Test
    @DisplayName("상품 수정 실패 - 수정 시 가격이 잘못되면 예외 발생(400)")
    public void testUpdateProductFailedInvalidPrice() {
        // Given: 기존 상품
        Long productId = 1L;
        Product product = Product.create("셔츠", 30000, 50);
        product = setProductId(product, productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        // When & Then: 잘못된 가격으로 수정 시도
        assertThatThrownBy(() -> productDomainService.updateProduct(
                productId, "셔츠", -1000, 100
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("상품 가격은 0보다 커야");
    }

    // ============ deleteProduct 테스트 ============

    @Test
    @DisplayName("상품 삭제 성공 - 상품이 저장소에서 삭제된다")
    public void testDeleteProductSuccess() {
        // Given: 삭제할 상품
        Long productId = 1L;
        Product product = Product.create("셔츠", 30000, 50);
        product = setProductId(product, productId);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        doNothing().when(productRepository).delete(product);

        // When: 상품 삭제
        productDomainService.deleteProduct(productId);

        // Then: delete 메서드가 호출되어야 함
        verify(productRepository, times(1)).delete(product);
    }

    @Test
    @DisplayName("상품 삭제 실패 - 존재하지 않는 상품을 삭제하려 하면 예외 발생(404)")
    public void testDeleteProductNotFound() {
        // Given: 존재하지 않는 상품
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> productDomainService.deleteProduct(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("요청한 상품을 찾을 수 없");

        // delete 메서드가 호출되지 않아야 함
        verify(productRepository, never()).delete(any());
    }

    // ============ getProduct 테스트 ============

    @Test
    @DisplayName("상품 조회 성공 - 상품 ID로 상품을 조회한다")
    public void testGetProductSuccess() {
        // Given: 저장된 상품
        Long productId = 1L;
        Product product = Product.create("셔츠", 30000, 50);
        product = setProductId(product, productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        // When: 상품 조회
        Product result = productDomainService.getProduct(productId);

        // Then: 상품이 반환되어야 함
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("셔츠");
        verify(productRepository, times(1)).findById(productId);
    }

    @Test
    @DisplayName("상품 조회 실패 - 존재하지 않는 상품을 조회하면 예외 발생(404)")
    public void testGetProductNotFound() {
        // Given: 존재하지 않는 상품
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> productDomainService.getProduct(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("요청한 상품을 찾을 수 없");
    }

    @Test
    @DisplayName("상품 조회 실패 - 상품 ID가 null이면 예외 발생(400)")
    public void testGetProductNullId() {
        // When & Then: null ID로 조회
        assertThatThrownBy(() -> productDomainService.getProduct(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("상품 ID는 필수");
    }

    // ============ getProducts 테스트 ============

    @Test
    @DisplayName("상품 목록 조회 성공 - 모든 상품이 반환된다")
    public void testGetProductsSuccess() {
        // Given: 여러 상품
        Product product1 = Product.create("셔츠", 30000, 50);
        Product product2 = Product.create("팬츠", 60000, 30);
        List<Product> products = Arrays.asList(product1, product2);

        when(productRepository.findAll()).thenReturn(products);

        // When: 상품 목록 조회
        List<Product> result = productDomainService.getProducts();

        // Then: 모든 상품이 반환되어야 함
        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(product1, product2);
    }

    @Test
    @DisplayName("상품 목록 조회 성공 - 상품이 없으면 빈 리스트가 반환된다")
    public void testGetProductsEmpty() {
        // Given: 상품이 없음
        when(productRepository.findAll()).thenReturn(Arrays.asList());

        // When: 상품 목록 조회
        List<Product> result = productDomainService.getProducts();

        // Then: 빈 리스트가 반환되어야 함
        assertThat(result).isEmpty();
    }

    // ============ processOrderItem 테스트 ============

    @Test
    @DisplayName("주문 반영 성공 - 재고가 차감되고 판매량이 증가한다")
    public void testProcessOrderItemSuccess() {
        // Given: 상품과 주문 수량
        Long productId = 1L;
        Integer orderQuantity = 5;

        Product product = Product.create("셔츠", 30000, 50);
        product = setProductId(product, productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        Integer initialStock = product.getStockQuantity();

        // When: 주문 항목 반영
        Product result = productDomainService.processOrderItem(productId, orderQuantity);

        // Then: 재고가 차감되고 판매량이 증가해야 함
        assertThat(result.getStockQuantity()).isEqualTo(initialStock - orderQuantity);
        assertThat(result.getSoldQuantity()).isEqualTo(orderQuantity);
    }

    @Test
    @DisplayName("주문 반영 실패 - 재고가 부족하면 예외 발생(400)")
    public void testProcessOrderItemInsufficientStock() {
        // Given: 충분하지 않은 재고
        Long productId = 1L;
        Integer orderQuantity = 200;

        Product product = Product.create("셔츠", 30000, 50);
        product = setProductId(product, productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        // When & Then: BadRequestException 발생
        assertThatThrownBy(() -> productDomainService.processOrderItem(productId, orderQuantity))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("재고가 부족");
    }

    @Test
    @DisplayName("주문 반영 실패 - 주문 수량이 유효하지 않으면 예외 발생(400)")
    public void testProcessOrderItemInvalidQuantity() {
        // Given: 잘못된 주문 수량
        Long productId = 1L;

        Product product = Product.create("셔츠", 30000, 50);
        product = setProductId(product, productId);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        // When & Then: 0 이하의 수량으로 요청
        assertThatThrownBy(() -> productDomainService.processOrderItem(productId, 0))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("주문 수량은 1개 이상이어야");
    }

    @Test
    @DisplayName("주문 반영 실패 - 상품이 없으면 예외 발생(404)")
    public void testProcessOrderItemProductNotFound() {
        // Given: 존재하지 않는 상품
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then: NotFoundException 발생
        assertThatThrownBy(() -> productDomainService.processOrderItem(999L, 5))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("요청한 상품을 찾을 수 없");
    }

    // 헬퍼 메서드
    private Product setProductId(Product product, Long id) {
        try {
            var field = Product.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(product, id);
            return product;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
