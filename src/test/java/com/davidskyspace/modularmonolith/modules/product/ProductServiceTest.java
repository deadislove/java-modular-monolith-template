package com.davidskyspace.modularmonolith.modules.product;

import com.davidskyspace.modularmonolith.common.exception.ResourceNotFoundException;
import com.davidskyspace.modularmonolith.modules.product.dto.request.CreateProductRequest;
import com.davidskyspace.modularmonolith.modules.product.dto.response.ProductResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
    }

    @Test
    void getProductByIdReturnsProductWhenFound() {
        ProductEntity entity = new ProductEntity("Widget", "A widget", BigDecimal.valueOf(9.99), 10);
        when(productRepository.findById(1L)).thenReturn(Optional.of(entity));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response.name()).isEqualTo("Widget");
        assertThat(response.stock()).isEqualTo(10);
    }

    @Test
    void getProductByIdThrowsWhenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createProductPersistsAndReturnsResponse() {
        ProductEntity saved = new ProductEntity("Gadget", "A gadget", BigDecimal.valueOf(19.99), 5);
        when(productRepository.save(any(ProductEntity.class))).thenReturn(saved);

        ProductResponse response = productService.createProduct(
                new CreateProductRequest("Gadget", "A gadget", BigDecimal.valueOf(19.99), 5));

        assertThat(response.name()).isEqualTo("Gadget");
    }
}
