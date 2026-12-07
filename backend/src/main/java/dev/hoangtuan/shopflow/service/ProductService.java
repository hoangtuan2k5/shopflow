package dev.hoangtuan.shopflow.service;

import dev.hoangtuan.shopflow.dto.catalog.ProductDto;
import dev.hoangtuan.shopflow.exception.catalog.ProductNotFoundException;
import dev.hoangtuan.shopflow.integration.storage.ProductImageStorage;
import dev.hoangtuan.shopflow.repository.jpa.ProductRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

  private final ProductRepository productRepository;

  private final ProductImageStorage imageStorage;

  public ProductService(ProductRepository productRepository, ProductImageStorage imageStorage) {
    this.imageStorage = imageStorage;
    this.productRepository = productRepository;
  }

  public ProductDto.Page getProducts(int limit, long after, String query) {
    String pattern =
        "%"
            + query
                .strip()
                .toLowerCase(Locale.forLanguageTag("vi"))
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_")
            + "%";
    var rows = productRepository.findActivePage(after, pattern, PageRequest.of(0, limit + 1));
    var items = rows.stream().limit(limit).map(this::toListItem).toList();
    return new ProductDto.Page(items, rows.size() > limit ? items.getLast().id().toString() : null);
  }

  public ProductDto.Detail getProduct(Long id) {
    ProductRepository.ProductView product =
        productRepository.findActiveById(id).orElseThrow(ProductNotFoundException::new);
    List<ProductDto.SizeOption> sizes =
        productRepository.findSizesByProductId(id).stream()
            .map(s -> new ProductDto.SizeOption(s.getId(), s.getLabel(), s.getAvailableQuantity()))
            .toList();
    List<ProductDto.ListItem> relatedProducts =
        product.getCategory() == null || product.getCategory().isBlank()
            ? List.of()
            : productRepository
                .findRelatedActiveByCategory(
                    product.getCategory(), product.getId(), PageRequest.of(0, 8))
                .stream()
                .map(this::toListItem)
                .toList();
    return new ProductDto.Detail(
        product.getId(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        ProductDto.StockStatus.valueOf(product.getStockStatus()),
        imageStorage.url(product.getImageKey()),
        sizes,
        relatedProducts);
  }

  private ProductDto.ListItem toListItem(ProductRepository.ProductView product) {
    return new ProductDto.ListItem(
        product.getId(),
        product.getName(),
        product.getPrice(),
        ProductDto.StockStatus.valueOf(product.getStockStatus()),
        imageStorage.url(product.getImageKey()));
  }
}
