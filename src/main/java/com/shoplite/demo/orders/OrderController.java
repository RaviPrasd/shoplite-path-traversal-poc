package com.shoplite.demo.orders;

import com.shoplite.demo.auth.SessionKeys;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.util.Map;

@RestController
public class OrderController {

    private final OrderRepository orders;

    public OrderController(OrderRepository orders) {
        this.orders = orders;
    }

    // Finding A1 (pre-login)
    @GetMapping("/public/track")
    public QueryResult track(@RequestParam String orderRef) {
        return orders.findByOrderRef(orderRef);
    }

    // Finding A2 (post-login)
    @GetMapping("/account/orders")
    public QueryResult myOrders(@SessionAttribute(SessionKeys.ACCOUNT_ID) String accountId) {
        return orders.findByAccountId(accountId);
    }

    @GetMapping("/public/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
