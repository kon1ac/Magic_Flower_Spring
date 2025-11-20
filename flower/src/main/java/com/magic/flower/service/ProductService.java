package com.magic.flower.service;

import com.magic.flower.exception.BusinessException;
import com.magic.flower.exception.ResourceNotFoundException;
import com.magic.flower.model.Product;
import com.magic.flower.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryService categoryService;

    // ========== CRUD OPERATIONS ==========

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Page<Product> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    public List<Product> getAllActiveProducts() {
        return productRepository.findByIsActiveTrue();
    }

    public Page<Product> getAllActiveProducts(Pageable pageable) {
        return productRepository.findByIsActiveTrue(pageable);
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    public Product createProduct(Product product) {
        validateProduct(product);

        // Set default values if not provided
        if (product.getIsActive() == null) {
            product.setIsActive(true);
        }
        if (product.getStockQuantity() == null) {
            product.setStockQuantity(0);
        }

        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product productDetails) {
        Product product = getProductById(id);

        product.setProductName(productDetails.getProductName());
        product.setDescription(productDetails.getDescription());
        product.setPrice(productDetails.getPrice());
        product.setCategory(productDetails.getCategory());
        product.setSupplier(productDetails.getSupplier());
        product.setStockQuantity(productDetails.getStockQuantity());

        if (productDetails.getIsActive() != null) {
            product.setIsActive(productDetails.getIsActive());
        }

        validateProduct(product);
        return productRepository.save(product);
    }

    public Product saveProduct(Product product) {
        validateProduct(product);
        return productRepository.save(product);
    }

    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        productRepository.delete(product);
    }

    // ========== STATUS MANAGEMENT ==========

    public Product activateProduct(Long id) {
        Product product = getProductById(id);
        product.setIsActive(true);
        return productRepository.save(product);
    }

    public Product deactivateProduct(Long id) {
        Product product = getProductById(id);
        product.setIsActive(false);
        return productRepository.save(product);
    }

    public Product toggleProductStatus(Long id) {
        Product product = getProductById(id);
        product.setIsActive(!product.getIsActive());
        return productRepository.save(product);
    }

    // ========== STOCK MANAGEMENT ==========

    public Product updateStock(Long id, Integer quantity) {
        if (quantity < 0) {
            throw new BusinessException("Stock quantity cannot be negative");
        }

        Product product = getProductById(id);
        product.setStockQuantity(quantity);
        return productRepository.save(product);
    }

    public Product increaseStock(Long id, Integer amount) {
        if (amount <= 0) {
            throw new BusinessException("Increase amount must be positive");
        }

        Product product = getProductById(id);
        product.setStockQuantity(product.getStockQuantity() + amount);
        return productRepository.save(product);
    }

    public Product decreaseStock(Long id, Integer amount) {
        if (amount <= 0) {
            throw new BusinessException("Decrease amount must be positive");
        }

        Product product = getProductById(id);
        if (product.getStockQuantity() < amount) {
            throw new BusinessException("Insufficient stock. Available: " + product.getStockQuantity() +
                    ", requested: " + amount);
        }

        product.setStockQuantity(product.getStockQuantity() - amount);
        return productRepository.save(product);
    }

    public Product reserveStock(Long id, Integer amount) {
        return decreaseStock(id, amount);
    }

    public Product releaseStock(Long id, Integer amount) {
        return increaseStock(id, amount);
    }

    // ========== SEARCH AND FILTER OPERATIONS ==========

    public List<Product> getProductsByCategory(Long categoryId) {
        // Validate category exists
        categoryService.getCategoryById(categoryId);
        return productRepository.findByCategoryCategoryIdAndIsActiveTrue(categoryId);
    }

    public List<Product> getAvailableProducts() {
        return productRepository.findByStockQuantityGreaterThanAndIsActiveTrue(0);
    }

    public List<Product> getProductsBySupplier(Long supplierId) {
        return productRepository.findAll().stream()
                .filter(p -> p.getSupplier() != null &&
                        p.getSupplier().getSupplierId().equals(supplierId) &&
                        p.getIsActive())
                .toList();
    }

    public List<Product> searchProductsByName(String name) {
        return productRepository.findAll().stream()
                .filter(p -> p.getIsActive() &&
                        p.getProductName().toLowerCase().contains(name.toLowerCase()))
                .toList();
    }

    public List<Product> searchProducts(String keyword) {
        return productRepository.findAll().stream()
                .filter(p -> p.getIsActive() &&
                        (p.getProductName().toLowerCase().contains(keyword.toLowerCase()) ||
                                (p.getDescription() != null &&
                                        p.getDescription().toLowerCase().contains(keyword.toLowerCase()))))
                .toList();
    }

    public List<Product> getProductsByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        return productRepository.findAll().stream()
                .filter(p -> p.getIsActive() &&
                        p.getPrice().compareTo(minPrice) >= 0 &&
                        p.getPrice().compareTo(maxPrice) <= 0)
                .toList();
    }

    public List<Product> getProductsInStock() {
        return getAvailableProducts();
    }

    // ========== STOCK ALERTS ==========

    public List<Product> getLowStockProducts(int threshold) {
        return productRepository.findAll().stream()
                .filter(p -> p.getIsActive() &&
                        p.getStockQuantity() <= threshold &&
                        p.getStockQuantity() > 0)
                .toList();
    }

    public List<Product> getOutOfStockProducts() {
        return productRepository.findAll().stream()
                .filter(p -> p.getIsActive() && p.getStockQuantity() == 0)
                .toList();
    }

    public List<Product> getOverstockProducts(int threshold) {
        return productRepository.findAll().stream()
                .filter(p -> p.getIsActive() && p.getStockQuantity() > threshold)
                .toList();
    }

    public boolean needsRestock(Long productId, int threshold) {
        Product product = getProductById(productId);
        return product.getIsActive() && product.getStockQuantity() <= threshold;
    }

    // ========== ANALYTICS AND STATISTICS ==========

    public Long getActiveProductsCount() {
        return productRepository.countByIsActiveTrue();
    }

    public Long getTotalProductsCount() {
        return productRepository.count();
    }

    public Long getOutOfStockCount() {
        return (long) getOutOfStockProducts().size();
    }

    public Long getLowStockCount(int threshold) {
        return (long) getLowStockProducts(threshold).size();
    }

    public BigDecimal getTotalInventoryValue() {
        return productRepository.findAll().stream()
                .filter(Product::getIsActive)
                .map(p -> p.getPrice().multiply(BigDecimal.valueOf(p.getStockQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Product getMostExpensiveProduct() {
        return productRepository.findAll().stream()
                .filter(Product::getIsActive)
                .max((p1, p2) -> p1.getPrice().compareTo(p2.getPrice()))
                .orElse(null);
    }

    public Product getLeastExpensiveProduct() {
        return productRepository.findAll().stream()
                .filter(Product::getIsActive)
                .min((p1, p2) -> p1.getPrice().compareTo(p2.getPrice()))
                .orElse(null);
    }

    public Product getBestSellingProduct() {
        // This would typically require order data
        // For now, return product with lowest stock (assuming it's popular)
        return productRepository.findAll().stream()
                .filter(Product::getIsActive)
                .min((p1, p2) -> p1.getStockQuantity().compareTo(p2.getStockQuantity()))
                .orElse(null);
    }

    // ========== VALIDATION AND CHECKS ==========

    public boolean isProductAvailable(Long id) {
        Optional<Product> product = productRepository.findById(id);
        return product.isPresent() &&
                product.get().getIsActive() &&
                product.get().getStockQuantity() > 0;
    }

    public boolean productExists(Long id) {
        return productRepository.existsById(id);
    }

    public boolean isProductNameAvailable(String productName, Long excludeId) {
        return productRepository.findAll().stream()
                .noneMatch(p -> p.getProductName().equalsIgnoreCase(productName) &&
                        !p.getProductId().equals(excludeId));
    }

    public void validateProductAvailability(Long productId, Integer quantity) {
        Product product = getProductById(productId);

        if (!product.getIsActive()) {
            throw new BusinessException("Product is not available: " + product.getProductName());
        }

        if (product.getStockQuantity() < quantity) {
            throw new BusinessException("Insufficient stock for product: " + product.getProductName() +
                    ". Available: " + product.getStockQuantity() +
                    ", requested: " + quantity);
        }
    }

    // ========== BATCH OPERATIONS ==========

    public List<Product> bulkUpdateStock(List<Long> productIds, Integer newStock) {
        if (newStock < 0) {
            throw new BusinessException("Stock quantity cannot be negative");
        }

        return productIds.stream()
                .map(id -> {
                    Product product = getProductById(id);
                    product.setStockQuantity(newStock);
                    return productRepository.save(product);
                })
                .toList();
    }

    public List<Product> bulkActivateProducts(List<Long> productIds) {
        return productIds.stream()
                .map(this::activateProduct)
                .toList();
    }

    public List<Product> bulkDeactivateProducts(List<Long> productIds) {
        return productIds.stream()
                .map(this::deactivateProduct)
                .toList();
    }

    public void bulkDeleteProducts(List<Long> productIds) {
        productIds.forEach(this::deleteProduct);
    }

    // ========== PRIVATE METHODS ==========

    private void validateProduct(Product product) {
        if (product.getProductName() == null || product.getProductName().trim().isEmpty()) {
            throw new BusinessException("Product name is required");
        }

        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Product price must be positive");
        }

        if (product.getStockQuantity() == null || product.getStockQuantity() < 0) {
            throw new BusinessException("Stock quantity cannot be negative");
        }

        // Check for duplicate product names (case insensitive)
        if (product.getProductId() == null) { // New product
            if (!isProductNameAvailable(product.getProductName(), null)) {
                throw new BusinessException("Product with name '" + product.getProductName() + "' already exists");
            }
        } else { // Existing product
            if (!isProductNameAvailable(product.getProductName(), product.getProductId())) {
                throw new BusinessException("Product with name '" + product.getProductName() + "' already exists");
            }
        }
    }

    // ========== IMPORT/EXPORT HELPERS ==========

    public Product importProduct(Product product) {
        // For import, we might want to handle duplicates differently
        try {
            return createProduct(product);
        } catch (BusinessException e) {
            // If product exists, update it
            if (e.getMessage().contains("already exists")) {
                Product existing = findProductByName(product.getProductName());
                return updateProduct(existing.getProductId(), product);
            }
            throw e;
        }
    }

    private Product findProductByName(String productName) {
        return productRepository.findAll().stream()
                .filter(p -> p.getProductName().equalsIgnoreCase(productName))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with name: " + productName));
    }

    // ========== PRODUCT RELATIONSHIPS ==========

    public List<Product> getRelatedProducts(Long productId) {
        Product product = getProductById(productId);
        if (product.getCategory() == null) {
            return List.of();
        }

        return getProductsByCategory(product.getCategory().getCategoryId()).stream()
                .filter(p -> !p.getProductId().equals(productId))
                .limit(4) // Limit to 4 related products
                .toList();
    }

    public List<Product> getFeaturedProducts() {
        return getAvailableProducts().stream()
                .sorted((p1, p2) -> p2.getStockQuantity().compareTo(p1.getStockQuantity())) // Sort by stock (descending)
                .limit(8) // Limit to 8 featured products
                .toList();
    }

    public List<Product> getNewArrivals(int limit) {
        return getAllActiveProducts().stream()
                .sorted((p1, p2) -> p2.getCreatedAt().compareTo(p1.getCreatedAt())) // Sort by creation date (newest first)
                .limit(limit)
                .toList();
    }
}