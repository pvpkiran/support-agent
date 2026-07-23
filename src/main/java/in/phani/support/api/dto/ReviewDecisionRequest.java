package in.phani.support.api.dto;

import lombok.Builder;

@Builder
public record ReviewDecisionRequest(
        boolean approved,
        String feedback
) {}