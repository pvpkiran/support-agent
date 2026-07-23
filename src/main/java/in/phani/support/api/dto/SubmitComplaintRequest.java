package in.phani.support.api.dto;

import lombok.Builder;

@Builder
public record SubmitComplaintRequest(
        String customerEmail,
        String complaintText
) {}