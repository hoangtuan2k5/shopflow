package dev.hoangtuan.shopflow.controller;

import dev.hoangtuan.shopflow.dto.catalog.ProductDto;
import dev.hoangtuan.shopflow.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Catalog")
@RestController
@RequestMapping("/products")
public class CatalogController {

  private final ProductService productService;

  CatalogController(ProductService productService) {
    this.productService = productService;
  }

  @GetMapping
  ProductDto.Page getProducts(
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit,
      @RequestParam(defaultValue = "0") @PositiveOrZero long after,
      @RequestParam(defaultValue = "") @Size(max = 255) String q,
      @RequestParam(required = false) @PositiveOrZero BigDecimal minPrice,
      @RequestParam(required = false) @PositiveOrZero BigDecimal maxPrice) {
    return productService.getProducts(limit, after, q, minPrice, maxPrice);
  }

  @GetMapping("/{id}")
  ProductDto.Detail getProduct(@PathVariable Long id) {
    return productService.getProduct(id);
  }
}
