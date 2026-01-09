# Project Backend

This is a Java Spring Boot backend project for an e-commerce or similar application. It provides RESTful APIs for authentication, product management, cart, orders, payments, and more.

## Features
- User authentication and authorization
- Product and category management
- Cart and wishlist functionality
- Order processing and tracking
- Payment integration (e.g., Razorpay)
- Dashboard statistics and sales reports
- GraphQL client support

## Project Structure
```
src/
  main/
    java/org/example/demo/project/
      controller/    # REST controllers
      dto/           # Data Transfer Objects
      model/         # Entity models
      repositery/    # Data repositories
      security/      # Security configuration
      Service/       # Business logic
      config/        # App configuration
    resources/
      application.properties
      graphql-client/
      static/
      templates/
  test/
    java/org/example/demo/project/
      ProjectApplicationTests.java
```

## Getting Started

### Prerequisites
- Java 17 or later
- Maven 3.6+

### Build & Run
```sh
./mvnw clean install
./mvnw spring-boot:run
```

The application will start on `http://localhost:8080` by default.

### Configuration
Edit `src/main/resources/application.properties` to set up database, payment gateway, and other environment-specific settings.

## Testing
Run tests with:
```sh
./mvnw test
```

## Folder Descriptions
- `controller/` — API endpoints
- `dto/` — Request/response objects
- `model/` — JPA entities
- `repositery/` — Spring Data repositories
- `security/` — Security and JWT config
- `Service/` — Service layer
- `config/` — Application configuration

## API Endpoints

### AuthController (`/api/auth`)
- `POST   /register` — Register a new user
- `POST   /register/admin` — Register a new admin
- `POST   /login` — User login
- `GET    /profile` — Get current user profile

### ProductController (`/api/products`)
- `POST   /` — Create product (admin)
- `GET    /all` — List all products (with pagination/sorting)
- `GET    /{id}` — Get product by ID
- `PUT    /{id}` — Update product (admin)
- `DELETE /{id}` — Delete product (admin)
- `GET    /category/{categoryId}` — List products by category
- `GET    /search?q=...` — Search products
- `GET    /filter` — Filter products (by category, price, etc.)
- `GET    /new-arrivals` — List new arrivals

### CategoryController (`/api/categories`)
- `POST   /` — Create category (admin)
- `GET    /` — List all categories
- `GET    /{id}` — Get category by ID
- `PUT    /{id}` — Update category (admin)
- `DELETE /{id}` — Delete category (admin)

### CartController (`/api/cart`)
- `POST   /add` — Add item to cart
- `GET    /` — Get cart
- `PUT    /update/{productId}` — Update cart item quantity
- `PUT    /increase/{productId}` — Increase quantity
- `PUT    /decrease/{productId}` — Decrease quantity
- `DELETE /remove/{productId}` — Remove item from cart
- `DELETE /clear` — Clear cart
- `GET    /count` — Get cart items count

### WishlistController (`/api/wishlist`)
- `POST   /add/{productId}` — Add to wishlist
- `GET    /` — Get wishlist
- `DELETE /remove/{productId}` — Remove from wishlist
- `GET    /check/{productId}` — Check if product is in wishlist
- `GET    /count` — Get wishlist count
- `POST   /move-to-cart/{productId}` — Move item to cart

### OrderController (`/api/orders`)
- `POST   /` — Create order
- `GET    /` — Get user orders
- `GET    /{orderId}` — Get order by ID
- `GET    /number/{orderNumber}` — Get order by number
- `PUT    /{orderId}/cancel` — Cancel order
- `GET    /admin/all` — Get all orders (admin)
- `PUT    /admin/{orderId}/status` — Update order status (admin)

### PaymentController (`/api/payments`)
- `POST   /create-order` — Create payment order
- `POST   /verify` — Verify payment
- `GET    /order/{orderId}` — Get payment by order ID
- `GET    /order/{orderId}/all` — Get all payments for order
- `POST   /webhook` — Handle payment webhook
- `POST   /refund` — Initiate refund

### AdminController (`/api/admin`)
- `GET    /dashboard/stats` — Get dashboard statistics
- `GET    /users` — List all users
- `PUT    /users/{userId}/role` — Update user role
- `PUT    /users/{userId}/toggle-status` — Toggle user status
- `GET    /products/low-stock` — Get low stock products
- `POST   /reports/sales` — Generate sales report
- `GET    /reports/popular-products` — Get popular products report
- `GET    /system/health` — System health check
- `POST   /products/bulk-update` — Bulk update products
- `PUT    /products/{productId}/stock` — Update product stock
- `GET    /analytics/categories` — Category analytics

## License
This project is for educational/demo purposes. Add your license as needed.
