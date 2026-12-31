package com.qingning.mall.product.service;

import com.qingning.mall.common.api.PageResult;
import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.product.model.Category;
import com.qingning.mall.product.model.HomeView;
import com.qingning.mall.product.model.ProductAttribute;
import com.qingning.mall.product.model.ProductDetail;
import com.qingning.mall.product.model.ProductRow;
import com.qingning.mall.product.model.ProductSearchQuery;
import com.qingning.mall.product.model.ProductSummary;
import com.qingning.mall.product.model.Review;
import com.qingning.mall.product.model.Sku;
import com.qingning.mall.product.model.StockChangeRequest;
import com.qingning.mall.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);
    private static final int FEATURED_LIMIT = 20;
    private static final int HOT_SALES_LIMIT = 6;
    private static final int RECOMMEND_LIMIT = 6;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_QUANTITY = 9999;
    private static final int MAX_KEYWORD_LENGTH = 60;
    private static final Set<String> SORTS = Set.of("default", "sales", "price_asc", "price_desc", "new");

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public HomeView getHome() {
        return new HomeView(
                productRepository.findBanners(),
                productRepository.findCategories(),
                productRepository.findHotKeywords(),
                productRepository.findFeatured(FEATURED_LIMIT),
                productRepository.findHotSales(HOT_SALES_LIMIT));
    }

    public List<Category> getCategories() {
        return productRepository.findCategories();
    }

    public PageResult<ProductSummary> search(ProductSearchQuery rawQuery) {
        ProductSearchQuery query = normalize(rawQuery);
        List<Long> categoryIds = resolveCategoryIds(query.categoryId());
        if (query.categoryId() != null && categoryIds.isEmpty()) {
            return PageResult.of(List.of(), 0, query.page(), query.size());
        }
        return productRepository.search(query, categoryIds);
    }

    public ProductDetail getDetail(long id) {
        ProductRow row = productRepository.findProduct(id)
                .orElseThrow(() -> BusinessException.notFound("宝贝不存在或已下架"));
        String categoryName = productRepository.findCategories().stream()
                .filter(category -> category.id() == row.categoryId())
                .map(Category::name)
                .findFirst()
                .orElse("其他");
        List<Sku> skus = productRepository.findSkus(id);
        List<Review> reviews = productRepository.findReviews(id);
        List<ProductSummary> recommend = productRepository.findRecommendations(row.categoryId(), id, RECOMMEND_LIMIT);

        return new ProductDetail(
                row.id(),
                row.categoryId(),
                categoryName,
                row.title(),
                row.subtitle(),
                row.price(),
                row.originalPrice(),
                row.sales(),
                row.stock(),
                splitList(row.images()),
                splitList(row.tags()),
                row.shopName(),
                row.shopLocation(),
                parseAttributes(row.attributes()),
                skus,
                splitList(row.services()),
                row.detailText(),
                splitList(row.detailImages()),
                reviews,
                recommend);
    }

    public void decreaseStock(long productId, StockChangeRequest request) {
        StockChangeRequest change = validateStockChange(request);
        boolean decreased = productRepository.decreaseStock(productId, change.skuId(), change.quantity());
        if (!decreased) {
            throw BusinessException.conflict("商品库存不足或规格已下架");
        }
    }

    public void increaseStock(long productId, StockChangeRequest request) {
        StockChangeRequest change = validateStockChange(request);
        boolean increased = productRepository.increaseStock(productId, change.skuId(), change.quantity());
        if (!increased) {
            log.warn("Restore stock skipped: sku {} of product {} not found", change.skuId(), productId);
        }
    }

    private StockChangeRequest validateStockChange(StockChangeRequest request) {
        if (request == null || request.skuId() == null || request.quantity() == null) {
            throw BusinessException.badRequest("请指定商品规格与数量");
        }
        if (request.quantity() <= 0 || request.quantity() > MAX_QUANTITY) {
            throw BusinessException.badRequest("数量必须在 1 到 " + MAX_QUANTITY + " 之间");
        }
        return request;
    }

    private ProductSearchQuery normalize(ProductSearchQuery query) {
        if (query == null) {
            return new ProductSearchQuery(null, null, "default", null, null, 1, DEFAULT_PAGE_SIZE);
        }
        String keyword = query.keyword() == null || query.keyword().isBlank() ? null : query.keyword().trim();
        if (keyword != null && keyword.length() > MAX_KEYWORD_LENGTH) {
            throw BusinessException.badRequest("搜索关键词不能超过 " + MAX_KEYWORD_LENGTH + " 个字符");
        }
        String sort = query.sort() == null || !SORTS.contains(query.sort()) ? "default" : query.sort();
        int page = Math.max(query.page(), 1);
        int size = query.size() <= 0 ? DEFAULT_PAGE_SIZE : Math.min(query.size(), MAX_PAGE_SIZE);
        validatePriceRange(query.minPrice(), query.maxPrice());
        return new ProductSearchQuery(keyword, query.categoryId(), sort, query.minPrice(), query.maxPrice(), page, size);
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.signum() < 0) {
            throw BusinessException.badRequest("最低价格不能小于 0");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw BusinessException.badRequest("最高价格不能小于 0");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw BusinessException.badRequest("最低价格不能高于最高价格");
        }
    }

    /**
     * 商品挂在子类目下，选中父类目时把其全部子类目一起检索。
     */
    private List<Long> resolveCategoryIds(Long categoryId) {
        if (categoryId == null) {
            return List.of();
        }
        List<Category> categories = productRepository.findCategories();
        boolean exists = categories.stream().anyMatch(category -> category.id() == categoryId);
        if (!exists) {
            return List.of();
        }
        List<Long> children = categories.stream()
                .filter(category -> category.parentId() == categoryId)
                .map(Category::id)
                .toList();
        return children.isEmpty() ? List.of(categoryId) : children;
    }

    private static List<String> splitList(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    private static List<ProductAttribute> parseAttributes(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split("\\|"))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(item -> item.split(":", 2))
                .filter(parts -> parts.length == 2)
                .map(parts -> new ProductAttribute(parts[0].trim(), parts[1].trim()))
                .toList();
    }
}
