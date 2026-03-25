package com.shopingmall.infrastructure.persistence.product;

import com.shopingmall.domain.product.model.Product;
import com.shopingmall.domain.product.repository.ProductRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaProductRepository implements ProductRepository {

    private final SpringDataProductJpaRepository springDataProductJpaRepository;

    @Override
    public Product save(Product product) {
        return springDataProductJpaRepository.save(product);
    }

    @Override
    public Optional<Product> findById(Long id) {
        return springDataProductJpaRepository.findById(id);
    }

    @Override
    public List<Product> findAll() {
        return springDataProductJpaRepository.findAll();
    }

    @Override
    public void delete(Product product) {
        springDataProductJpaRepository.delete(product);
    }

    @Override
    public void deleteById(Long id) {
        springDataProductJpaRepository.deleteById(id);
    }
}
