package com.shoplite.demo.orders;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {

    private static final String COLUMNS = "order_ref, status, item, ship_city, customer_name, amount";

    private final JdbcTemplate jdbc;

    public OrderRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Public order tracking (pre-login). */
    public QueryResult findByOrderRef(String orderRef) {
        String sql = "SELECT " + COLUMNS + " FROM orders WHERE order_ref = '" + orderRef + "'";
        return new QueryResult(sql, jdbc.queryForList(sql));
    }

    /** My Orders (post-login). */
    public QueryResult findByAccountId(String accountId) {
        String sql = "SELECT " + COLUMNS + " FROM orders WHERE account_id = '" + accountId + "'";
        return new QueryResult(sql, jdbc.queryForList(sql));
    }
}
