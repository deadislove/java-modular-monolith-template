package com.davidskyspace.modularmonolith.modules.product;

import com.davidskyspace.modularmonolith.common.exception.ResourceNotFoundException;
import com.davidskyspace.modularmonolith.modules.product.dto.request.CreateProductRequest;
import com.davidskyspace.modularmonolith.modules.product.dto.request.UpdateProductRequest;
import com.davidskyspace.modularmonolith.modules.product.dto.response.ProductResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll().stream().map(this::toResponse).toList();
    }

    public ProductResponse getProductById(Long id) {
        return toResponse(findEntityById(id));
    }

    public ProductResponse createProduct(CreateProductRequest request) {
        ProductEntity entity = new ProductEntity(
                request.name(), request.description(), request.price(), request.stock());
        return toResponse(productRepository.save(entity));
    }

    public ProductResponse updateProduct(Long id, UpdateProductRequest request) {
        ProductEntity entity = findEntityById(id);
        entity.setName(request.name());
        entity.setDescription(request.description());
        entity.setPrice(request.price());
        entity.setStock(request.stock());
        return toResponse(productRepository.save(entity));
    }

    public void deleteProduct(Long id) {
        ProductEntity entity = findEntityById(id);
        productRepository.delete(entity);
    }

    private ProductEntity findEntityById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private ProductResponse toResponse(ProductEntity entity) {
        return new ProductResponse(
                entity.getId(), entity.getName(), entity.getDescription(),
                entity.getPrice(), entity.getStock(), entity.getCreatedAt());
    }
}
