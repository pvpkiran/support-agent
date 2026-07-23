package in.phani.support.service;

import in.phani.support.model.Customer;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MockCustomerService {

    private final JdbcClient jdbcClient;

    public Optional<Customer> findByEmail(String email) {
        return jdbcClient.sql("SELECT * FROM customers WHERE email = :email")
                .param("email", email.toLowerCase())
                .query((rs, _) -> Customer.builder()
                        .email(rs.getString("email"))
                        .name(rs.getString("name"))
                        .tier(rs.getString("tier"))
                        .totalOrders(rs.getInt("total_orders"))
                        .previousComplaints(rs.getInt("previous_complaints"))
                        .blacklisted(rs.getBoolean("blacklisted"))
                        .build())
                .optional();
    }

    public String summarise(Customer customer) {
        return """
                Customer: %s (%s)
                Tier: %s
                Total orders: %d
                Previous complaints: %d
                Blacklisted: %s
                """.formatted(
                customer.name(), customer.email(),
                customer.tier(),
                customer.totalOrders(),
                customer.previousComplaints(),
                customer.blacklisted() ? "YES" : "No"
        );
    }
}