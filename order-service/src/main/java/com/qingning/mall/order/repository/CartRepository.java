package com.qingning.mall.order.repository;

import com.qingning.mall.order.model.CartItem;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class CartRepository {

    private static final String COLUMNS = """
            SELECT id, product_id AS productId, sku_id AS skuId, title, spec, image, price, quantity, selected
            FROM cart_item
            """;

    private static final RowMapper<CartItem> ITEM_MAPPER = CartRepository::mapItem;

    private final JdbcClient jdbcClient;

    public CartRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<CartItem> findByUser(String userId) {
        return jdbcClient.sql(COLUMNS + " WHERE user_id = :userId ORDER BY created_at DESC, id DESC")
                .param("userId", userId)
                .query(ITEM_MAPPER)
                .list();
    }

    public Optional<CartItem> findByIdAndUser(long id, String userId) {
        return jdbcClient.sql(COLUMNS + " WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .query(ITEM_MAPPER)
                .optional();
    }

    public Optional<CartItem> findByUserAndSku(String userId, long skuId) {
        return jdbcClient.sql(COLUMNS + " WHERE user_id = :userId AND sku_id = :skuId")
                .param("userId", userId)
                .param("skuId", skuId)
                .query(ITEM_MAPPER)
                .optional();
    }

    public List<CartItem> findByUserAndIds(String userId, Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Object> params = new ArrayList<>();
        params.add(userId);
        params.addAll(ids);
        String sql = COLUMNS + " WHERE user_id = ? AND id IN (" + placeholders(ids.size()) + ")";
        return jdbcClient.sql(sql).params(params).query(ITEM_MAPPER).list();
    }

    public void insert(String userId, long productId, long skuId, String title, String spec, String image,
                       BigDecimal price, int quantity, boolean selected) {
        jdbcClient.sql("""
                        INSERT INTO cart_item (user_id, product_id, sku_id, title, spec, image, price, quantity, selected)
                        VALUES (:userId, :productId, :skuId, :title, :spec, :image, :price, :quantity, :selected)
                        """)
                .param("userId", userId)
                .param("productId", productId)
                .param("skuId", skuId)
                .param("title", title)
                .param("spec", spec)
                .param("image", image)
                .param("price", price)
                .param("quantity", quantity)
                .param("selected", selected)
                .update();
    }

    public void refreshSnapshot(long id, String userId, String title, String spec, String image,
                                BigDecimal price, int quantity) {
        jdbcClient.sql("""
                        UPDATE cart_item
                        SET title = :title, spec = :spec, image = :image, price = :price, quantity = :quantity, selected = 1
                        WHERE id = :id AND user_id = :userId
                        """)
                .param("title", title)
                .param("spec", spec)
                .param("image", image)
                .param("price", price)
                .param("quantity", quantity)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public void updateItem(long id, String userId, int quantity, boolean selected) {
        jdbcClient.sql("UPDATE cart_item SET quantity = :quantity, selected = :selected WHERE id = :id AND user_id = :userId")
                .param("quantity", quantity)
                .param("selected", selected)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public void delete(long id, String userId) {
        jdbcClient.sql("DELETE FROM cart_item WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public void updateAllSelected(String userId, boolean selected) {
        jdbcClient.sql("UPDATE cart_item SET selected = :selected WHERE user_id = :userId")
                .param("selected", selected)
                .param("userId", userId)
                .update();
    }

    public void deleteSelected(String userId) {
        jdbcClient.sql("DELETE FROM cart_item WHERE user_id = :userId AND selected = 1")
                .param("userId", userId)
                .update();
    }

    public void deleteByIds(String userId, Collection<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        List<Object> params = new ArrayList<>();
        params.add(userId);
        params.addAll(ids);
        String sql = "DELETE FROM cart_item WHERE user_id = ? AND id IN (" + placeholders(ids.size()) + ")";
        jdbcClient.sql(sql).params(params).update();
    }

    private static CartItem mapItem(ResultSet rs, int rowNum) throws SQLException {
        return CartItem.of(
                rs.getLong("id"),
                rs.getLong("productId"),
                rs.getLong("skuId"),
                rs.getString("title"),
                rs.getString("spec"),
                rs.getString("image"),
                rs.getBigDecimal("price"),
                rs.getInt("quantity"),
                rs.getBoolean("selected"));
    }

    private static String placeholders(int count) {
        return java.util.stream.IntStream.range(0, count).mapToObj(index -> "?").collect(Collectors.joining(", "));
    }
}
