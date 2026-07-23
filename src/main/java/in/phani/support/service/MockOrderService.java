package in.phani.support.service;

import in.phani.support.model.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockOrderService {

    private final JdbcClient jdbcClient;

    public List<Order> findAllByEmail(String email) {
        return jdbcClient.sql("""
            SELECT * FROM orders WHERE customer_email = :email
            ORDER BY order_date DESC
            """)
                .param("email", email.toLowerCase())
                .query((rs, _) -> Order.builder()
                        .orderId(rs.getString("order_id"))
                        .customerEmail(rs.getString("customer_email"))
                        .status(rs.getString("status"))
                        .items(rs.getString("items"))
                        .totalAmount(rs.getString("total_amount"))
                        .orderDate(rs.getString("order_date"))
                        .deliveryDate(rs.getString("delivery_date"))
                        .trackingNumber(rs.getString("tracking_number"))
                        .carrier(rs.getString("carrier"))
                        .build())
                .list();
    }

    public String summarise(Order order) {
        return """
                Order ID: %s
                Status: %s
                Items: %s
                Total: %s
                Ordered: %s
                Expected delivery: %s
                Tracking: %s (%s)
                """.formatted(
                order.orderId(), order.status(), order.items(),
                order.totalAmount(), order.orderDate(), order.deliveryDate(),
                order.trackingNumber() != null ? order.trackingNumber() : "not yet assigned",
                order.carrier() != null ? order.carrier() : "TBD"
        );
    }
}