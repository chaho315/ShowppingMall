package com.shopingmall.interfaces.web.product;

import com.shopingmall.application.product.ProductQueryService;
import com.shopingmall.domain.product.model.Product;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Product", description = "상품 관련 API")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductQueryService productQueryService;

    @GetMapping("/{id}")
    @Operation(summary = "상품 상세 조회", description = "ID로 특정 상품 정보를 조회합니다")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상품 조회 성공"),
            @ApiResponse(responseCode = "404", description = "상품을 찾을 수 없음")
    })
    public ResponseEntity<ProductResponse> findOne(@PathVariable Long id) {
        Product product = productQueryService.findProduct(id);
        return ResponseEntity.ok(ProductResponse.from(product));
    }

    @GetMapping
    @Operation(summary = "전체 상품 목록 조회", description = "판매 중인 모든 상품의 목록을 조회합니다")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상품 목록 조회 성공")
    })
    public ResponseEntity<List<ProductResponse>> findAll() {
        List<ProductResponse> response = productQueryService.findProducts()
                .stream()
                .map(ProductResponse::from)
                .toList();

        return ResponseEntity.ok(response);
    }

    public record ProductResponse(Long id, String name, Integer price, Integer stockQuantity, Integer soldQuantity) {
        public static ProductResponse from(Product product) {
            return new ProductResponse(
                    product.getId(),
                    product.getName(),
                    product.getPrice(),
                    product.getStockQuantity(),
                    product.getSoldQuantity()
            );
        }
    }
}
