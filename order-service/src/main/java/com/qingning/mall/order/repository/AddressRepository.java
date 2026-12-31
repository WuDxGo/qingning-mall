package com.qingning.mall.order.repository;

import com.qingning.mall.order.model.Address;
import com.qingning.mall.order.model.AddressRequest;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class AddressRepository {

    private static final String COLUMNS = """
            SELECT id, receiver, phone, province, city, district, detail, tag, is_default AS isDefault
            FROM address
            """;

    private static final RowMapper<Address> ADDRESS_MAPPER = AddressRepository::mapAddress;

    private final JdbcClient jdbcClient;

    public AddressRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Address> findByUser(String userId) {
        return jdbcClient.sql(COLUMNS + " WHERE user_id = :userId ORDER BY is_default DESC, id DESC")
                .param("userId", userId)
                .query(ADDRESS_MAPPER)
                .list();
    }

    public Optional<Address> findByIdAndUser(long id, String userId) {
        return jdbcClient.sql(COLUMNS + " WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .query(ADDRESS_MAPPER)
                .optional();
    }

    public long countByUser(String userId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM address WHERE user_id = :userId")
                .param("userId", userId)
                .query(Long.class)
                .single();
    }

    public void insert(String userId, AddressRequest request, boolean isDefault) {
        jdbcClient.sql("""
                        INSERT INTO address (user_id, receiver, phone, province, city, district, detail, tag, is_default)
                        VALUES (:userId, :receiver, :phone, :province, :city, :district, :detail, :tag, :isDefault)
                        """)
                .param("userId", userId)
                .param("receiver", request.receiver().trim())
                .param("phone", request.phone().trim())
                .param("province", request.province().trim())
                .param("city", request.city().trim())
                .param("district", request.district().trim())
                .param("detail", request.detail().trim())
                .param("tag", request.tag() == null ? "" : request.tag().trim())
                .param("isDefault", isDefault)
                .update();
    }

    public void update(long id, String userId, AddressRequest request, boolean isDefault) {
        jdbcClient.sql("""
                        UPDATE address
                        SET receiver = :receiver, phone = :phone, province = :province, city = :city,
                            district = :district, detail = :detail, tag = :tag, is_default = :isDefault
                        WHERE id = :id AND user_id = :userId
                        """)
                .param("receiver", request.receiver().trim())
                .param("phone", request.phone().trim())
                .param("province", request.province().trim())
                .param("city", request.city().trim())
                .param("district", request.district().trim())
                .param("detail", request.detail().trim())
                .param("tag", request.tag() == null ? "" : request.tag().trim())
                .param("isDefault", isDefault)
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public void delete(long id, String userId) {
        jdbcClient.sql("DELETE FROM address WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    @Transactional
    public void setDefault(long id, String userId) {
        clearDefault(userId);
        jdbcClient.sql("UPDATE address SET is_default = 1 WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public void clearDefault(String userId) {
        jdbcClient.sql("UPDATE address SET is_default = 0 WHERE user_id = :userId")
                .param("userId", userId)
                .update();
    }

    /**
     * 删除默认地址后，如果还有地址但已无默认项，就把最新的一条设为默认，保证结算时有默认收货地址。
     */
    public void promoteLatestToDefaultIfNeeded(String userId) {
        jdbcClient.sql("""
                        UPDATE address SET is_default = 1
                        WHERE user_id = :userId
                          AND id = (SELECT id FROM (SELECT id FROM address WHERE user_id = :userId ORDER BY id DESC LIMIT 1) latest)
                          AND NOT EXISTS (SELECT 1 FROM address WHERE user_id = :userId AND is_default = 1)
                        """)
                .param("userId", userId)
                .update();
    }

    private static Address mapAddress(ResultSet rs, int rowNum) throws SQLException {
        return new Address(
                rs.getLong("id"),
                rs.getString("receiver"),
                rs.getString("phone"),
                rs.getString("province"),
                rs.getString("city"),
                rs.getString("district"),
                rs.getString("detail"),
                rs.getString("tag"),
                rs.getBoolean("isDefault"));
    }
}
