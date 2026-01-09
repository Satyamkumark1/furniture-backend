package org.example.demo.project.Service;
import org.example.demo.project.ProductSpecification;
import org.example.demo.project.dto.CategoryDto;
import org.example.demo.project.dto.ProductDto;
import org.example.demo.project.dto.ProductResponseDto;
import org.example.demo.project.model.Category;
import org.example.demo.project.model.Product;
import org.example.demo.project.repositery.CategoryRepository;
import org.example.demo.project.repositery.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private  FileUploadService fileUploadService;

    @Autowired
    private CategoryRepository categoryRepository;
    public ProductResponseDto updateProductStock(Long productId, Integer newStock) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));

        product.setStockQuantity(newStock);
        Product updatedProduct = productRepository.save(product);

        return convertToResponseDto(updatedProduct);
    }

    public List<ProductResponseDto> bulkUpdateProducts(List<Long> productIds, Boolean activeStatus) {
        List<Product> products = productRepository.findAllById(productIds);

        products.forEach(product -> product.setActive(activeStatus));
        List<Product> updatedProducts = productRepository.saveAll(products);

        return updatedProducts.stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDto> getProductsByStatus(Boolean active) {
        List<Product> products = productRepository.findByActive(active);
        return products.stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public ProductResponseDto createProduct(ProductDto productDto, Long categoryId) {
        // Check if SKU already exists
        if (productRepository.existsBySku(productDto.getSku())) {
            throw new RuntimeException("Product with SKU '" + productDto.getSku() + "' already exists");
        }

        // Get category
//        Category category = categoryRepository.findById(productDto.getCategoryId())
//                .orElseThrow(() -> new RuntimeException("Category not found with id: " + productDto.getCategoryId()));
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(()-> new RuntimeException("Category not found"));


        Product product = new Product();
        product.setName(productDto.getName());
        product.setDescription(productDto.getDescription());
        product.setPrice(productDto.getPrice());
        product.setDiscountPrice(productDto.getDiscountPrice());
        product.setSku(productDto.getSku());
        product.setMaterial(productDto.getMaterial());
        product.setDimensions(productDto.getDimensions());
        product.setColor(productDto.getColor());
        product.setWeight(productDto.getWeight());
        product.setStockQuantity(productDto.getStockQuantity());
        product.setImageUrls(productDto.getImageUrls());
        product.setCategory(category);
        product.setActive(productDto.getActive());


        Product savedProduct = productRepository.save(product);
        return convertToResponseDto(savedProduct);
    }

//    public List<ProductResponseDto> getAllProducts() {
//        return productRepository.findByActiveTrue()
//                .stream()
//                .map(this::convertToResponseDto)
//                .collect(Collectors.toList());
//    }

    public ProductResponseDto getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

        if (!product.isActive()) {
            throw new RuntimeException("Product is not available");
        }

        return convertToResponseDto(product);
    }

    public ProductResponseDto updateProduct(Long id, ProductDto productDto) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

        // Check if SKU is being changed and if it conflicts
        if (!product.getSku().equals(productDto.getSku()) &&
                productRepository.existsBySku(productDto.getSku())) {
            throw new RuntimeException("Product with SKU '" + productDto.getSku() + "' already exists");
        }

        Category category = categoryRepository.findById(productDto.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found with id: " + productDto.getCategoryId()));

        product.setName(productDto.getName());
        product.setDescription(productDto.getDescription());
        product.setPrice(productDto.getPrice());
        product.setDiscountPrice(productDto.getDiscountPrice());
        product.setSku(productDto.getSku());
        product.setMaterial(productDto.getMaterial());
        product.setDimensions(productDto.getDimensions());
        product.setColor(productDto.getColor());
        product.setWeight(productDto.getWeight());
        product.setStockQuantity(productDto.getStockQuantity());
        product.setImageUrls(productDto.getImageUrls());
        product.setCategory(category);
        product.setActive(productDto.getActive());

        Product updatedProduct = productRepository.save(product);
        return convertToResponseDto(updatedProduct);
    }

    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
        productRepository.delete(product);
    }

    public List<ProductResponseDto> getProductsByCategory(Long categoryId) {
        return productRepository.findByActiveTrueAndCategoryId(categoryId)
                .stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDto> searchProducts(String query) {
        return productRepository.searchProducts(query)
                .stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDto> filterProducts(Long categoryId, BigDecimal minPrice,
                                                   BigDecimal maxPrice, String material,
                                                   String search, Boolean inStock) {
        Specification<Product> spec = ProductSpecification.filterProducts(
                categoryId, minPrice, maxPrice, material, search, inStock
        );

        List<Product> products = productRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
        return products.stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDto> getNewArrivals(int limit) {
        return productRepository.findNewArrivals(limit)
                .stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public List<ProductResponseDto> getProductsLowStock(Integer threshold) {
        return productRepository.findByStockQuantityGreaterThan(threshold)
                .stream()
                .filter(product -> product.getStockQuantity() <= threshold)
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    private ProductResponseDto convertToResponseDto(Product product) {
        ProductResponseDto dto = new ProductResponseDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setPrice(product.getPrice());
        dto.setDiscountPrice(product.getDiscountPrice());
        dto.setSku(product.getSku());
        dto.setMaterial(product.getMaterial());
        dto.setDimensions(product.getDimensions());
        dto.setColor(product.getColor());
        dto.setWeight(product.getWeight());
        dto.setStockQuantity(product.getStockQuantity());
        dto.setImageUrls(product.getImageUrls());
        dto.setActive(product.isActive());
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());

        // Convert category to DTO
        CategoryDto categoryDto = new CategoryDto();
        categoryDto.setId(product.getCategory().getId());
        categoryDto.setName(product.getCategory().getName());
        categoryDto.setDescription(product.getCategory().getDescription());
        categoryDto.setImageUrl(product.getCategory().getImageUrl());
        dto.setCategory(categoryDto);

        return dto;
    }

    public List<ProductResponseDto> getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Sort sort = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageableDetails = PageRequest.of(pageNumber, pageSize, sort);
        Page<Product> productsPage = productRepository.findAll(pageableDetails);
        List<Product> product = productsPage.getContent();
        return product.stream()
                .map(this::convertToResponseDto)
                .collect(Collectors.toList());
    }

    public ProductResponseDto addImageToProduct(List<MultipartFile> image, Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(()-> new RuntimeException("Product not find"));

        java.util.List<String> imageUrl = fileUploadService.uploadMultipleImages(image);
        product.setImageUrls(imageUrl);

        Product updatedProduct = productRepository.save(product);

        return convertToResponseDto(updatedProduct);
    }

}