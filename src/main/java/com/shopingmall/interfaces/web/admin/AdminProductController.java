package com.shopingmall.interfaces.web.admin;

import com.shopingmall.application.product.ProductCommandService;
import com.shopingmall.application.product.ProductQueryService;
import com.shopingmall.domain.product.model.Product;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Product", description = "관리자 상품 관리 API")
public class AdminProductController {

    private final ProductCommandService productCommandService;
    private final ProductQueryService productQueryService;
    private static final String UPLOAD_DIR = "uploads/products";

    /**
     * 상품 등록
     */
    @PostMapping
    @Operation(summary = "상품 등록", description = "새로운 상품을 등록합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "상품 등록 성공"),
            @ApiResponse(responseCode = "400", description = "입력 값 검증 실패"),
            @ApiResponse(responseCode = "403", description = "권한 없음")
    })
    public ResponseEntity<ProductResponse> createProduct(
            @RequestParam String name,
            @RequestParam Integer price,
            @RequestParam Integer stockQuantity,
            @RequestParam String description,
            @RequestParam(required = false) MultipartFile image) {
        
        // 이미지 업로드
        String imageUrl = null;
        if (image != null && !image.isEmpty()) {
            imageUrl = uploadImage(image);
        }
        
        // 상품 생성
        Product product = new Product(name, price, stockQuantity, imageUrl, description);
        Product savedProduct = productCommandService.save(product);
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ProductResponse(savedProduct));
    }

    /**
     * 상품 수정
     */
    @PutMapping("/{id}")
    @Operation(summary = "상품 수정", description = "기존 상품 정보를 수정합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상품 수정 성공"),
            @ApiResponse(responseCode = "404", description = "상품을 찾을 수 없음"),
            @ApiResponse(responseCode = "403", description = "권한 없음")
    })
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam Integer price,
            @RequestParam Integer stockQuantity) {
        
        Product product = productQueryService.findProduct(id);
        product.updateInfo(name, price, stockQuantity);
        Product updatedProduct = productCommandService.save(product);
        
        return ResponseEntity.ok(new ProductResponse(updatedProduct));
    }

    /**
     * 상품 삭제
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "상품 삭제", description = "상품을 삭제합니다.")
    @SecurityRequirement(name = "Bearer Authentication")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "상품 삭제 성공"),
            @ApiResponse(responseCode = "404", description = "상품을 찾을 수 없음"),
            @ApiResponse(responseCode = "403", description = "권한 없음")
    })
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productCommandService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * 이미지 업로드
     */
    private String uploadImage(MultipartFile file) {
        try {
            // 업로드 디렉토리 생성
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 파일명 생성 (UUID 사용)
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String filename = UUID.randomUUID().toString() + extension;
            
            // 파일 저장
            Path filePath = uploadPath.resolve(filename);
            file.transferTo(filePath.toFile());
            
            // URL 반환 (실제 환경에서는 S3 등 클라우드 저장소 사용 권장)
            return "/uploads/products/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("이미지 업로드 실패", e);
        }
    }

    public record ProductResponse(
            Long id,
            String name,
            Integer price,
            Integer stockQuantity,
            Integer soldQuantity,
            String imageUrl
    ) {
        public ProductResponse(Product product) {
            this(product.getId(), product.getName(), product.getPrice(), 
                 product.getStockQuantity(), product.getSoldQuantity(), product.getImageUrl());
        }
    }
}
