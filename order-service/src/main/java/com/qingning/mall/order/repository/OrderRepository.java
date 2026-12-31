package com.qingning.mall.order.repository;

import com.qingning.mall.order.model.OrderItem;
import com.qingning.mall.order.model.OrderRow;
import com.qingning.mall.order.model.OrderStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Repository
public class OrderRepository {

    private static final String COLUMNS = """
            SELECT id, user_id AS userId, status, total_amount AS totalAmount, freight, pay_amount AS payAmount,
                   receiver, phone, address, remark,
                   DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') AS createdAt,
                   DATE_FORMAT(paid_at, '%Y-%m-%d %H:%i:%s') AS paidAt,
                   DATE_FORMAT(shipped_at, '%Y-%m-%d %H:%i:%s') AS shippedAt,
                   DATE_FORMAT(finished_at, '%Y-%m-%d %H:%i:%s') AS finishedAt,
                   DATE_FORMAT(canceled_at, '%Y-%m-%d %H:%i:%s') AS canceledAt
            FROM orders
            """;

    private static final String ITEM_COLUMNS = """
            SELECT id, product_id AS productId, sku_id AS skuId, title, spec, image, price, quantity, subtotal
            FROM order_item
            """;

    private static final RowMapper<OrderRow> ORDER_MAPPER = OrderRepository::mapOrder;
    private static final RowMapper<OrderItem> ITEM_MAPPER = OrderRepository::mapItem;

    private final JdbcClient jdbcClient;

    public OrderRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void insertOrder(String id, String userId, OrderStatus status, BigDecimal totalAmount, BigDecimal freight,
                            BigDecimal payAmount, String receiver, String phone, String address, String remark) {
        jdbcClient.sql("""
                        INSERT INTO orders (id, user_id, status, total_amount, freight, pay_amount, receiver, phone, address, remark)
                        VALUES (:id, :userId, :status, :totalAmount, :freight, :payAmount, :receiver, :phone, :address, :remark)
                        """)
                .param("id", id)
                .param("userId", userId)
                .param("status", status.name())
                .param("totalAmount", totalAmount)
                .param("freight", freight)
                .param("payAmount", payAmount)
                .param("receiver", receiver)
                .param("phone", phone)
                .param("address", address)
                .param("remark", remark == null ? "" : remark.trim())
                .update();
    }

    public void insertItem(String orderId, long productId, long skuId, String title, String spec, String image,
                           BigDecimal price, int quantity, BigDecimal subtotal) {
        jdbcClient.sql("""
                        INSERT INTO order_item (order_id, product_id, sku_id, title, spec, image, price, quantity, subtotal)
                        VALUES (:orderId, :productId, :skuId, :title, :spec, :image, :price, :quantity, :subtotal)
                        """)
                .param("orderId", orderId)
                .param("productId", productId)
                .param("skuId", skuId)
                .param("title", title)
                .param("spec", spec)
                .param("image", image)
                .param("price", price)
                .param("quantity", quantity)
                .param("subtotal", subtotal)
                .update();
    }

    public Optional<OrderRow> findByIdAndUser(String id, String userId) {
        return jdbcClient.sql(COLUMNS + " WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .query(ORDER_MAPPER)
                .optional();
    }

    public List<OrderRow> findByUser(String userId, OrderStatus status, int limit, int offset) {
        String where = status == null ? " WHERE user_id = :userId" : " WHERE user_id = :userId AND status = :status";
        var spec = jdbcClient.sql(COLUMNS + where + " ORDER BY created_at DESC, id DESC LIMIT :limit OFFSET :offset")
                .param("userId", userId)
                .param("limit", limit)
                .param("offset", offset);
        if (status != null) {
            spec = spec.param("status", status.name());
        }
        return spec.query(ORDER_MAPPER).list();
    }

    public long countByUser(String userId, OrderStatus status) {
        String sql = status == null
                ? "SELECT COUNT(*) FROM orders WHERE user_id = :userId"
                : "SELECT COUNT(*) FROM orders WHERE user_id = :userId AND status = :status";
        var spec = jdbcClient.sql(sql).param("userId", userId);
        if (status != null) {
            spec = spec.param("status", status.name());
        }
        return spec.query(Long.class).single();
    }

    public Map<OrderStatus, Long> countGroupedByStatus(String userId) {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        jdbcClient.sql("SELECT status, COUNT(*) AS total FROM orders WHERE user_id = :userId GROUP BY status")
                .param("userId", userId)
                .query(rs -> {
                    counts.put(OrderStatus.valueOf(rs.getString("status")), rs.getLong("total"));
                });
        return counts;
    }

    public List<OrderItem> findItems(String orderId) {
        return jdbcClient.sql(ITEM_COLUMNS + " WHERE order_id = :orderId ORDER BY id ASC")
                .param("orderId", orderId)
                .query(ITEM_MAPPER)
                .list();
    }

    public Map<String, List<OrderItem>> findItemsByOrderIds(Collection<String> orderIds) {
        if (orderIds.isEmpty()) {
            return Map.of();
        }
        List<Object> params = new ArrayList<>(orderIds);
        String sql = "SELECT order_id AS orderId, id, product_id AS productId, sku_id AS skuId, title, spec, image, price, quantity, subtotal"
                + " FROM order_item WHERE order_id IN (" + placeholders(orderIds.size()) + ") ORDER BY id ASC";
        Map<String, List<OrderItem>> grouped = new LinkedHashMap<>();
        jdbcClient.sql(sql).params(params).query(rs -> {
            grouped.computeIfAbsent(rs.getString("orderId"), key -> new ArrayList<>())
                    .add(mapItem(rs, 0));
        });
        return grouped;
    }

    public int markPaid(String userId, String id) {
        return jdbcClient.sql("""
                        UPDATE orders SET status = 'PENDING_SHIPMENT', paid_at = NOW()
                        WHERE id = :id AND user_id = :userId AND status = 'PENDING_PAYMENT'
                        """)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public int markShipped(String userId, String id) {
        return jdbcClient.sql("""
                        UPDATE orders SET status = 'PENDING_RECEIPT', shipped_at = NOW()
                        WHERE id = :id AND user_id = :userId AND status = 'PENDING_SHIPMENT'
                        """)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public int markFinished(String userId, String id) {
        return jdbcClient.sql("""
                        UPDATE orders SET status = 'COMPLETED', finished_at = NOW()
                        WHERE id = :id AND user_id = :userId AND status = 'PENDING_RECEIPT'
                        """)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public int markCanceled(String userId, String id) {
        return jdbcClient.sql("""
                        UPDATE orders SET status = 'CANCELED', canceled_at = NOW()
                        WHERE id = :id AND user_id = :userId AND status = 'PENDING_PAYMENT'
                        """)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    private static OrderRow mapOrder(ResultSet rs, int rowNum) throws SQLException {
        return new OrderRow(
                rs.getString("id"),
                rs.getString("userId"),
                OrderStatus.valueOf(rs.getString("status")),
                rs.getBigDecimal("totalAmount"),
                rs.getBigDecimal("freight"),
                rs.getBigDecimal("payAmount"),
                rs.getString("receiver"),
                rs.getString("phone"),
                rs.getString("address"),
                rs.getString("remark"),
                rs.getString("createdAt"),
                rs.getString("paidAt"),
                rs.getString("shippedAt"),
                rs.getString("finishedAt"),
                rs.getString("canceledAt"));
    }

    private static OrderItem mapItem(ResultSet rs, int rowNum) throws SQLException {
        return new OrderItem(
                rs.getLong("id"),
                rs.getLong("productId"),
                rs.getLong("skuId"),
                rs.getString("title"),
                rs.getString("spec"),
                rs.getString("image"),
                rs.getBigDecimal("price"),
                rs.getInt("quantity"),
                rs.getBigDecimal("subtotal"));
    }

    private static String placeholders(int count) {
        return IntStream.range(0, count).mapToObj(index -> "?").collect(Collectors.joining(", "));
    }
}
