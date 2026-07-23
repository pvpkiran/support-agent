package in.phani.support.model;

import lombok.Builder;

@Builder
public record Customer(
        String email,
        String name,
        String tier,
        int totalOrders,
        int previousComplaints,
        boolean blacklisted
) {}