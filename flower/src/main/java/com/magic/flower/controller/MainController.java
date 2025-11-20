package com.magic.flower.controller;

import com.magic.flower.model.*;
import com.magic.flower.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class MainController {

    @Autowired
    private UserService userService;

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private SupplierService supplierService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private AdminService adminService;

    // ========== PUBLIC ROUTES ==========

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("pageTitle", "Главная");

        // Получаем статистику для главной страницы
        long totalProducts = productService.getAllActiveProducts().size();
        long totalCategories = categoryService.getAllActiveCategories().size();
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("totalCategories", totalCategories);

        // Последние товары для отображения
        List<Product> recentProducts = productService.getAllActiveProducts();
        if (recentProducts.size() > 6) {
            recentProducts = recentProducts.subList(0, 6);
        }
        model.addAttribute("recentProducts", recentProducts);

        return "index";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("pageTitle", "Вход");
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("pageTitle", "Регистрация");
        return "register";
    }

    @GetMapping("/catalog")
    public String catalog(Model model) {
        model.addAttribute("pageTitle", "Каталог");

        List<Product> products = productService.getAllActiveProducts();
        List<Category> categories = categoryService.getAllActiveCategories();

        model.addAttribute("products", products);
        model.addAttribute("categories", categories);

        return "catalog";
    }

    @GetMapping("/cart")
    public String cart(Model model) {
        model.addAttribute("pageTitle", "Корзина");
        return "cart";
    }

    @GetMapping("/orders")
    public String userOrders(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        model.addAttribute("pageTitle", "Мои заказы");

        try {
            if (userDetails != null) {
                User user = userService.findByUsername(userDetails.getUsername());
                List<Order> orders = orderService.getUserOrders(user.getUserId());

                // Статистика для пользователя
                long totalOrders = orders.size();
                long pendingOrders = orders.stream().filter(o -> "pending".equals(o.getStatus())).count();
                long processingOrders = orders.stream().filter(o -> "processing".equals(o.getStatus())).count();
                long completedOrders = orders.stream().filter(o -> "completed".equals(o.getStatus())).count();
                long cancelledOrders = orders.stream().filter(o -> "cancelled".equals(o.getStatus())).count();

                model.addAttribute("orders", orders);
                model.addAttribute("totalOrders", totalOrders);
                model.addAttribute("pendingOrders", pendingOrders);
                model.addAttribute("processingOrders", processingOrders);
                model.addAttribute("completedOrders", completedOrders);
                model.addAttribute("cancelledOrders", cancelledOrders);
            } else {
                model.addAttribute("orders", List.of());
                model.addAttribute("totalOrders", 0);
                model.addAttribute("pendingOrders", 0);
                model.addAttribute("processingOrders", 0);
                model.addAttribute("completedOrders", 0);
                model.addAttribute("cancelledOrders", 0);
            }
        } catch (Exception e) {
            model.addAttribute("orders", List.of());
            model.addAttribute("totalOrders", 0);
            model.addAttribute("pendingOrders", 0);
            model.addAttribute("processingOrders", 0);
            model.addAttribute("completedOrders", 0);
            model.addAttribute("cancelledOrders", 0);
        }

        return "orders";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("pageTitle", "О нас");
        return "about";
    }

    @GetMapping("/contact")
    public String contact(Model model) {
        model.addAttribute("pageTitle", "Контакты");
        return "contact";
    }

    // ========== ADMIN ROUTES ==========

    @GetMapping("/admin")
    public String adminDashboard(Model model) {
        model.addAttribute("pageTitle", "Админ-панель");

        // Статистика для админ-панели
        try {
            Long totalUsers = userService.getTotalUsersCount();
            Long totalProducts = productService.getTotalProductsCount();
            Long totalOrders = orderService.getTotalOrdersCount();
            Long pendingOrders = orderService.getOrdersCountByStatus("pending");
            BigDecimal totalRevenue = orderService.getTotalRevenue();

            model.addAttribute("totalUsers", totalUsers);
            model.addAttribute("totalProducts", totalProducts);
            model.addAttribute("totalOrders", totalOrders);
            model.addAttribute("pendingOrders", pendingOrders);
            model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        } catch (Exception e) {
            // В случае ошибки устанавливаем значения по умолчанию
            model.addAttribute("totalUsers", 0L);
            model.addAttribute("totalProducts", 0L);
            model.addAttribute("totalOrders", 0L);
            model.addAttribute("pendingOrders", 0L);
            model.addAttribute("totalRevenue", BigDecimal.ZERO);
        }

        return "admin/dashboard";
    }

    @GetMapping("/admin/users")
    public String adminUsers(Model model) {
        model.addAttribute("pageTitle", "Управление пользователями");

        List<User> users = userService.getAllUsers();
        List<Role> roles = roleService.getAllRoles();

        // Статистика
        long totalUsers = users.size();
        long activeUsers = users.stream().filter(User::getIsActive).count();
        long adminUsers = users.stream().filter(u -> "admin".equals(u.getRole().getRoleName())).count();
        long managerUsers = users.stream().filter(u -> "manager".equals(u.getRole().getRoleName())).count();

        model.addAttribute("users", users);
        model.addAttribute("roles", roles);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("activeUsers", activeUsers);
        model.addAttribute("adminUsers", adminUsers);
        model.addAttribute("managerUsers", managerUsers);

        return "admin/users";
    }

    @GetMapping("/admin/products")
    public String adminProducts(Model model) {
        model.addAttribute("pageTitle", "Управление товарами");
        List<Product> products = productService.getAllProducts();
        model.addAttribute("products", products);
        return "admin/products";
    }

    @GetMapping("/admin/orders")
    public String adminOrders(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        model.addAttribute("pageTitle", "Управление заказами");
        try {
            List<Order> orders = orderService.getAllOrders();
            model.addAttribute("orders", orders);

            // Статистика для админа
            Long totalOrders = orderService.getTotalOrdersCount();
            Long pendingOrders = orderService.getOrdersCountByStatus("pending");
            Long processingOrders = orderService.getOrdersCountByStatus("processing");
            Long completedOrders = orderService.getOrdersCountByStatus("completed");
            Long cancelledOrders = orderService.getOrdersCountByStatus("cancelled");
            BigDecimal totalRevenue = orderService.getTotalRevenue();

            model.addAttribute("totalOrders", totalOrders);
            model.addAttribute("pendingOrders", pendingOrders);
            model.addAttribute("processingOrders", processingOrders);
            model.addAttribute("completedOrders", completedOrders);
            model.addAttribute("cancelledOrders", cancelledOrders);
            model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);

        } catch (Exception e) {
            model.addAttribute("orders", List.of());
            model.addAttribute("totalOrders", 0L);
            model.addAttribute("pendingOrders", 0L);
            model.addAttribute("processingOrders", 0L);
            model.addAttribute("completedOrders", 0L);
            model.addAttribute("cancelledOrders", 0L);
            model.addAttribute("totalRevenue", BigDecimal.ZERO);
        }
        return "admin/orders";
    }

    @GetMapping("/admin/reviews")
    public String adminReviews(Model model) {
        model.addAttribute("pageTitle", "Модерация отзывов");
        List<Review> reviews = reviewService.getPendingReviews();
        model.addAttribute("reviews", reviews);
        return "admin/reviews";
    }

    // Детальная страница заказа для админа
    @GetMapping("/admin/orders/{id}")
    public String adminOrderDetails(@PathVariable Long id, Model model) {
        model.addAttribute("pageTitle", "Детали заказа");
        try {
            Order order = orderService.getOrderById(id);
            model.addAttribute("order", order);
            return "admin/order-details";
        } catch (Exception e) {
            return "redirect:/admin/orders";
        }
    }

    // Страницы создания/редактирования товаров для админа
    @GetMapping("/admin/products/create")
    public String adminCreateProduct(Model model) {
        model.addAttribute("pageTitle", "Создание товара");
        List<Category> categories = categoryService.getAllActiveCategories();
        List<Supplier> suppliers = supplierService.getAllActiveSuppliers();
        model.addAttribute("categories", categories);
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("product", new Product());
        return "admin/product-form";
    }

    @GetMapping("/admin/products/edit/{id}")
    public String adminEditProduct(@PathVariable Long id, Model model) {
        model.addAttribute("pageTitle", "Редактирование товара");
        try {
            Product product = productService.getProductById(id);
            List<Category> categories = categoryService.getAllActiveCategories();
            List<Supplier> suppliers = supplierService.getAllActiveSuppliers();
            model.addAttribute("product", product);
            model.addAttribute("categories", categories);
            model.addAttribute("suppliers", suppliers);
            return "admin/product-form";
        } catch (Exception e) {
            return "redirect:/admin/products";
        }
    }

    // ========== MANAGER ROUTES ==========

    @GetMapping("/manager")
    public String managerDashboard(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        model.addAttribute("pageTitle", "Панель менеджера");

        // Статистика для менеджера
        try {
            User manager = userService.findByUsername(userDetails.getUsername());
            Long totalOrders = orderService.getTotalOrdersCount();
            Long pendingOrders = orderService.getOrdersCountByStatus("pending");
            Long processingOrders = orderService.getOrdersCountByStatus("processing");
            Long managerOrders = (long) orderService.getManagerOrders(manager.getUserId()).size();
            BigDecimal totalRevenue = orderService.getTotalRevenue();

            model.addAttribute("totalOrders", totalOrders);
            model.addAttribute("pendingOrders", pendingOrders);
            model.addAttribute("processingOrders", processingOrders);
            model.addAttribute("managerOrders", managerOrders);
            model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        } catch (Exception e) {
            model.addAttribute("totalOrders", 0L);
            model.addAttribute("pendingOrders", 0L);
            model.addAttribute("processingOrders", 0L);
            model.addAttribute("managerOrders", 0L);
            model.addAttribute("totalRevenue", BigDecimal.ZERO);
        }

        return "manager/dashboard";
    }

    @GetMapping("/manager/orders")
    public String managerOrders(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        model.addAttribute("pageTitle", "Управление заказами");
        try {
            List<Order> orders = orderService.getAllOrders();
            model.addAttribute("orders", orders);

            // Статистика для менеджера
            Long totalOrders = orderService.getTotalOrdersCount();
            Long pendingOrders = orderService.getOrdersCountByStatus("pending");
            Long processingOrders = orderService.getOrdersCountByStatus("processing");
            Long completedOrders = orderService.getOrdersCountByStatus("completed");

            model.addAttribute("totalOrders", totalOrders);
            model.addAttribute("pendingOrders", pendingOrders);
            model.addAttribute("processingOrders", processingOrders);
            model.addAttribute("completedOrders", completedOrders);

        } catch (Exception e) {
            model.addAttribute("orders", List.of());
            model.addAttribute("totalOrders", 0L);
            model.addAttribute("pendingOrders", 0L);
            model.addAttribute("processingOrders", 0L);
            model.addAttribute("completedOrders", 0L);
        }
        return "manager/orders";
    }

    @GetMapping("/manager/my-orders")
    public String managerMyOrders(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        model.addAttribute("pageTitle", "Мои заказы");
        try {
            User manager = userService.findByUsername(userDetails.getUsername());
            List<Order> orders = orderService.getManagerOrders(manager.getUserId());
            model.addAttribute("orders", orders);
        } catch (Exception e) {
            model.addAttribute("orders", List.of());
        }
        return "manager/my-orders";
    }

    @GetMapping("/manager/orders/{id}")
    public String managerOrderDetails(@PathVariable Long id, Model model) {
        model.addAttribute("pageTitle", "Детали заказа");
        try {
            Order order = orderService.getOrderById(id);
            model.addAttribute("order", order);
            return "manager/order-details";
        } catch (Exception e) {
            return "redirect:/manager/orders";
        }
    }

    @GetMapping("/manager/products")
    public String managerProducts(Model model) {
        model.addAttribute("pageTitle", "Управление товарами");
        List<Product> products = productService.getAllProducts();
        model.addAttribute("products", products);
        return "manager/products";
    }

    @GetMapping("/manager/reviews")
    public String managerReviews(Model model) {
        model.addAttribute("pageTitle", "Модерация отзывов");
        List<Review> reviews = reviewService.getPendingReviews();
        model.addAttribute("reviews", reviews);
        return "manager/reviews";
    }

    // Страницы создания/редактирования товаров для менеджера
    @GetMapping("/manager/products/create")
    public String managerCreateProduct(Model model) {
        model.addAttribute("pageTitle", "Создание товара");
        List<Category> categories = categoryService.getAllActiveCategories();
        List<Supplier> suppliers = supplierService.getAllActiveSuppliers();
        model.addAttribute("categories", categories);
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("product", new Product());
        return "manager/product-form";
    }

    @GetMapping("/manager/products/edit/{id}")
    public String managerEditProduct(@PathVariable Long id, Model model) {
        model.addAttribute("pageTitle", "Редактирование товара");
        try {
            Product product = productService.getProductById(id);
            List<Category> categories = categoryService.getAllActiveCategories();
            List<Supplier> suppliers = supplierService.getAllActiveSuppliers();
            model.addAttribute("product", product);
            model.addAttribute("categories", categories);
            model.addAttribute("suppliers", suppliers);
            return "manager/product-form";
        } catch (Exception e) {
            return "redirect:/manager/products";
        }
    }

    @Autowired
    private RoleService roleService;
}