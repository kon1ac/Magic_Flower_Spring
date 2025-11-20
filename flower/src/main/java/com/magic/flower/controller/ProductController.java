package com.magic.flower.controller;

import com.magic.flower.dto.ProductDTO;
import com.magic.flower.model.Category;
import com.magic.flower.model.Product;
import com.magic.flower.model.Supplier;
import com.magic.flower.service.CategoryService;
import com.magic.flower.service.ProductService;
import com.magic.flower.service.SupplierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private SupplierService supplierService;

    // ========== PUBLIC ENDPOINTS ==========

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        List<Product> products = productService.getAllActiveProducts();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/active")
    public ResponseEntity<List<Product>> getActiveProducts() {
        List<Product> products = productService.getAllActiveProducts();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/available")
    public ResponseEntity<List<Product>> getAvailableProducts() {
        List<Product> products = productService.getAvailableProducts();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/featured")
    public ResponseEntity<List<Product>> getFeaturedProducts() {
        try {
            List<Product> products = productService.getFeaturedProducts();
            return ResponseEntity.ok(products);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable Long categoryId) {
        List<Product> products = productService.getProductsByCategory(categoryId);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        try {
            Product product = productService.getProductById(id);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ========== MANAGER/ADMIN ENDPOINTS ==========

    @GetMapping("/all")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<List<Product>> getAllProductsForManagement() {
        List<Product> products = productService.getAllProducts();
        return ResponseEntity.ok(products);
    }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> createProduct(@RequestBody ProductDTO productDTO) {
        try {
            System.out.println("=== СОЗДАНИЕ ТОВАРА ===");
            System.out.println("Получен DTO: " + productDTO);

            Product product = new Product();
            product.setProductName(productDTO.getProductName());
            product.setDescription(productDTO.getDescription());
            product.setPrice(productDTO.getPrice());
            product.setStockQuantity(productDTO.getStockQuantity());
            product.setIsActive(productDTO.getIsActive() != null ? productDTO.getIsActive() : true);

            // Устанавливаем категорию если указана
            if (productDTO.getCategoryId() != null) {
                try {
                    Category category = categoryService.getCategoryById(productDTO.getCategoryId());
                    product.setCategory(category);
                    System.out.println("Установлена категория: " + category.getCategoryName());
                } catch (Exception e) {
                    System.out.println("Категория с ID " + productDTO.getCategoryId() + " не найдена");
                    return ResponseEntity.badRequest().body("Категория не найдена");
                }
            }

            // Устанавливаем поставщика если указан
            if (productDTO.getSupplierId() != null) {
                try {
                    Supplier supplier = supplierService.getSupplierByIdOrThrow(productDTO.getSupplierId());
                    product.setSupplier(supplier);
                    System.out.println("Установлен поставщик: " + supplier.getSupplierName());
                } catch (Exception e) {
                    System.out.println("Поставщик с ID " + productDTO.getSupplierId() + " не найден");
                    return ResponseEntity.badRequest().body("Поставщик не найден");
                }
            }

            Product savedProduct = productService.createProduct(product);
            System.out.println("Товар успешно создан с ID: " + savedProduct.getProductId());
            return ResponseEntity.ok(savedProduct);

        } catch (Exception e) {
            System.out.println("Ошибка при создании продукта: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Ошибка при создании товара: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<?> updateProduct(@PathVariable Long id, @RequestBody ProductDTO productDTO) {
        try {
            System.out.println("=== ОБНОВЛЕНИЕ ТОВАРА ===");
            System.out.println("ID из URL: " + id);
            System.out.println("Получен DTO: " + productDTO);

            // Проверяем, существует ли товар
            Product existingProduct;
            try {
                existingProduct = productService.getProductById(id);
                System.out.println("Найден существующий товар: " + existingProduct.getProductName() + " (ID: " + existingProduct.getProductId() + ")");
            } catch (Exception e) {
                System.out.println("Товар с ID " + id + " не найден");
                return ResponseEntity.notFound().build();
            }

            // Обновляем поля
            existingProduct.setProductName(productDTO.getProductName());
            existingProduct.setDescription(productDTO.getDescription());
            existingProduct.setPrice(productDTO.getPrice());
            existingProduct.setStockQuantity(productDTO.getStockQuantity());

            if (productDTO.getIsActive() != null) {
                existingProduct.setIsActive(productDTO.getIsActive());
            }

            // Обновляем категорию если указана
            if (productDTO.getCategoryId() != null) {
                try {
                    Category category = categoryService.getCategoryById(productDTO.getCategoryId());
                    existingProduct.setCategory(category);
                    System.out.println("Обновлена категория: " + category.getCategoryName());
                } catch (Exception e) {
                    System.out.println("Категория с ID " + productDTO.getCategoryId() + " не найдена");
                    existingProduct.setCategory(null);
                }
            } else {
                existingProduct.setCategory(null);
                System.out.println("Категория сброшена");
            }

            // Обновляем поставщика если указан
            if (productDTO.getSupplierId() != null) {
                try {
                    Supplier supplier = supplierService.getSupplierByIdOrThrow(productDTO.getSupplierId());
                    existingProduct.setSupplier(supplier);
                    System.out.println("Обновлен поставщик: " + supplier.getSupplierName());
                } catch (Exception e) {
                    System.out.println("Поставщик с ID " + productDTO.getSupplierId() + " не найден");
                    existingProduct.setSupplier(null);
                }
            } else {
                existingProduct.setSupplier(null);
                System.out.println("Поставщик сброшен");
            }

            System.out.println("Вызываем productService.updateProduct...");
            Product updatedProduct = productService.updateProduct(id, existingProduct);
            System.out.println("Товар успешно обновлен: " + updatedProduct.getProductId() + " - " + updatedProduct.getProductName());

            return ResponseEntity.ok(updatedProduct);

        } catch (Exception e) {
            System.out.println("Ошибка при обновлении продукта: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Ошибка при обновлении товара: " + e.getMessage());
        }
    }

    // ========== STATUS MANAGEMENT ==========

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> activateProduct(@PathVariable Long id) {
        try {
            Product product = productService.activateProduct(id);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> deactivateProduct(@PathVariable Long id) {
        try {
            Product product = productService.deactivateProduct(id);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/toggle-status")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> toggleProductStatus(@PathVariable Long id) {
        try {
            Product product = productService.toggleProductStatus(id);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ========== STOCK MANAGEMENT ==========

    @PutMapping("/{id}/stock")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> updateStock(@PathVariable Long id, @RequestParam Integer quantity) {
        try {
            Product product = productService.updateStock(id, quantity);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{id}/increase-stock")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> increaseStock(@PathVariable Long id, @RequestParam Integer amount) {
        try {
            Product product = productService.increaseStock(id, amount);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{id}/decrease-stock")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> decreaseStock(@PathVariable Long id, @RequestParam Integer amount) {
        try {
            Product product = productService.decreaseStock(id, amount);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ========== DELETE (ADMIN ONLY) ==========

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteProduct(@PathVariable Long id) {
        try {
            productService.deleteProduct(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/soft-delete")
    @PreAuthorize("hasRole('MANAGER') or hasRole('ADMIN')")
    public ResponseEntity<Product> softDeleteProduct(@PathVariable Long id) {
        try {
            Product product = productService.deactivateProduct(id);
            return ResponseEntity.ok(product);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}