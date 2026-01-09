package org.example.demo.project;

import org.example.demo.project.model.Product;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductSpecification {

    public static Specification<Product> filterProducts(
            Long categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String material,
            String searchQuery,
            Boolean inStock) {

        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Only show active products
            predicates.add(criteriaBuilder.equal(root.get("active"), true));

            if (categoryId != null) {
                predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
            }

            if (minPrice != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            if (material != null && !material.isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("material")),
                        "%" + material.toLowerCase() + "%"
                ));
            }

            if (searchQuery != null && !searchQuery.isEmpty()) {
                Predicate namePredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")),
                        "%" + searchQuery.toLowerCase() + "%"
                );
                Predicate descriptionPredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("description")),
                        "%" + searchQuery.toLowerCase() + "%"
                );
                Predicate materialPredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("material")),
                        "%" + searchQuery.toLowerCase() + "%"
                );
                predicates.add(criteriaBuilder.or(namePredicate, descriptionPredicate, materialPredicate));
            }

            if (inStock != null && inStock) {
                predicates.add(criteriaBuilder.greaterThan(root.get("stockQuantity"), 0));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}