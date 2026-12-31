package com.qingning.mall.product.repository;

import com.qingning.mall.common.api.PageResult;
import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.product.model.Banner;
import com.qingning.mall.product.model.Category;
import com.qingning.mall.product.model.HotKeyword;
import com.qingning.mall.product.model.ProductRow;
import com.qingning.mall.product.model.ProductSearchQuery;
import com.qingning.mall.product.model.ProductSummary;
import com.qingning.mall.product.model.Review;
import com.qingning.mall.product.model.Sku;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 商品域的全部 SQL 都集中在这里，服务层只做业务规则与数据组装。
 */
@Repository
public class ProductRepository {

    private static final String SUMMARY_COLUMNS = """
            SELECT id, title, subtitle, price, original_price AS originalPrice, sales,
                   main_image AS mainImage, tags, shop_name AS shopName, shop_location AS shopLocation
            FROM product
            """;

    private static final RowMapper<ProductSummary> SUMMARY_MAPPER = (rs, rowNum) -> new ProductSummary(
            rs.getLong("id"),
            rs.getString("title"),
            rs.getString("subtitle"),
            rs.getBigDecimal("price"),
            rs.getBigDecimal("originalPrice"),
            rs.getInt("sales"),
            rs.getString("mainImage"),
            splitList(rs.getString("tags")),
            rs.getString("shopName"),
            rs.getString("shopLocation"));

    private final JdbcClient jdbcClient;

    public ProductRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Banner> findBanners() {
        return jdbcClient.sql("SELECT id, title, subtitle, image, link, sort FROM banner ORDER BY sort ASC, id ASC")
                .query(Banner.class)
                .list();
    }

    public List<Category> findCategories() {
        return jdbcClient.sql("SELECT id, parent_id AS parentId, name, icon, sort FROM category ORDER BY sort ASC, id ASC")
                .query(Category.class)
                .list();
    }

    public List<HotKeyword> findHotKeywords() {
        return jdbcClient.sql("SELECT id, keyword FROM hot_keyword ORDER BY id ASC")
                .query(HotKeyword.class)
                .list();
    }

    public List<ProductSummary> findFeatured(int limit) {
        return jdbcClient.sql(SUMMARY_COLUMNS + " ORDER BY sales DESC, id ASC LIMIT :limit")
                .param("limit", limit)
                .query(SUMMARY_MAPPER)
                .list();
    }

    public List<ProductSummary> findHotSales(int limit) {
        return jdbcClient.sql(SUMMARY_COLUMNS + " ORDER BY sales DESC, id ASC LIMIT :limit")
                .param("limit", limit)
                .query(SUMMARY_MAPPER)
                .list();
    }

    public List<ProductSummary> findRecommendations(long categoryId, long excludeId, int limit) {
        return jdbcClient.sql(SUMMARY_COLUMNS + " WHERE category_id = :categoryId AND id <> :excludeId ORDER BY sales DESC, id ASC LIMIT :limit")
                .param("categoryId", categoryId)
                .param("excludeId", excludeId)
                .param("limit", limit)
                .query(SUMMARY_MAPPER)
                .list();
    }

    /**
     * 按条件分页检索商品。排序字段走白名单，避免把用户输入拼进 ORDER BY。
     */
    public PageResult<ProductSummary> search(ProductSearchQuery query, List<Long> categoryIds) {
        Map<String, Object> params = new HashMap<>();
        String where = buildWhere(query, categoryIds, params);

        Long total = jdbcClient.sql("SELECT COUNT(*) FROM product" + where)
                .params(params)
                .query(Long.class)
                .single();

        List<ProductSummary> items = jdbcClient.sql(SUMMARY_COLUMNS + where + " ORDER BY " + orderBy(query.sort()) + " LIMIT :limit OFFSET :offset")
                .params(params)
                .param("limit", query.size())
                .param("offset", (long) (query.page() - 1) * query.size())
                .query(SUMMARY_MAPPER)
                .list();
        return PageResult.of(items, total, query.page(), query.size());
    }

    public Optional<ProductRow> findProduct(long id) {
        return jdbcClient.sql("""
                        SELECT id, category_id AS categoryId, title, subtitle, price, original_price AS originalPrice,
                               sales, stock, main_image AS mainImage, images, tags, shop_name AS shopName,
                               shop_location AS shopLocation, attributes, detail_images AS detailImages,
                               detail_text AS detailText, services
                        FROM product WHERE id = :id
                        """)
                .param("id", id)
                .query(ProductRow.class)
                .optional();
    }

    public List<Sku> findSkus(long productId) {
        return jdbcClient.sql("""
                        SELECT id, product_id AS productId, spec_name AS specName, spec_value AS specValue,
                               price, stock, image
                        FROM product_sku WHERE product_id = :productId ORDER BY id ASC
                        """)
                .param("productId", productId)
                .query(Sku.class)
                .list();
    }

    public List<Review> findReviews(long productId) {
        return jdbcClient.sql("""
                        SELECT id, user_name AS userName, rating, content, spec,
                               DATE_FORMAT(created_at, '%Y-%m-%d') AS createdAt
                        FROM product_review WHERE product_id = :productId ORDER BY created_at DESC, id DESC
                        """)
                .param("productId", productId)
                .query(Review.class)
                .list();
    }

    /**
     * 条件更新保证并发下不会超卖；返回 false 表示库存不足或规格不属于该商品。
     */
    @Transactional
    public boolean decreaseStock(long productId, long skuId, int quantity) {
        int updated = jdbcClient.sql("""
                        UPDATE product_sku SET stock = stock - :quantity
                        WHERE id = :skuId AND product_id = :productId AND stock >= :quantity
                        """)
                .param("quantity", quantity)
                .param("skuId", skuId)
                .param("productId", productId)
                .update();
        if (updated == 0) {
            return false;
        }
        jdbcClient.sql("UPDATE product SET stock = GREATEST(stock - :quantity, 0) WHERE id = :productId")
                .param("quantity", quantity)
                .param("productId", productId)
                .update();
        return true;
    }

    /**
     * 取消订单时回补库存；规格已被删除则跳过，避免补偿动作影响主流程。
     */
    @Transactional
    public boolean increaseStock(long productId, long skuId, int quantity) {
        int updated = jdbcClient.sql("""
                        UPDATE product_sku SET stock = stock + :quantity
                        WHERE id = :skuId AND product_id = :productId
                        """)
                .param("quantity", quantity)
                .param("skuId", skuId)
                .param("productId", productId)
                .update();
        if (updated == 0) {
            return false;
        }
        jdbcClient.sql("UPDATE product SET stock = stock + :quantity WHERE id = :productId")
                .param("quantity", quantity)
                .param("productId", productId)
                .update();
        return true;
    }

    private String buildWhere(ProductSearchQuery query, List<Long> categoryIds, Map<String, Object> params) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        if (query.keyword() != null) {
            String like = "%" + query.keyword() + "%";
            where.append(" AND (title LIKE :keyword OR subtitle LIKE :keyword OR tags LIKE :keyword OR shop_name LIKE :keyword)");
            params.put("keyword", like);
        }
        if (!categoryIds.isEmpty()) {
            where.append(" AND category_id IN (");
            List<String> names = new ArrayList<>();
            for (int i = 0; i < categoryIds.size(); i++) {
                String name = "categoryId" + i;
                names.add(":" + name);
                params.put(name, categoryIds.get(i));
            }
            where.append(String.join(", ", names)).append(")");
        }
        if (query.minPrice() != null) {
            where.append(" AND price >= :minPrice");
            params.put("minPrice", query.minPrice());
        }
        if (query.maxPrice() != null) {
            where.append(" AND price <= :maxPrice");
            params.put("maxPrice", query.maxPrice());
        }
        return where.toString();
    }

    private static String orderBy(String sort) {
        return switch (sort) {
            case "sales" -> "sales DESC, id ASC";
            case "price_asc" -> "price ASC, id ASC";
            case "price_desc" -> "price DESC, id ASC";
            case "new" -> "created_at DESC, id DESC";
            default -> "sales DESC, id ASC";
        };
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
}
