package in.phani.support.model;

import lombok.Builder;

@Builder
public record Order(
        String orderId,
        String customerEmail,
        String status,
        String items,
        String totalAmount,
        String orderDate,
        String deliveryDate,
        String trackingNumber,
        String carrier
) {}
