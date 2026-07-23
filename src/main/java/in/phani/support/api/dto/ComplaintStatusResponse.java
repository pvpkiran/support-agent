package in.phani.support.api.dto;

import lombok.Builder;

@Builder
public record ComplaintStatusResponse(
        String complaintId,
        String status,
        String complaintType,
        String urgency,
        String proposedResolution,
        String finalResponse,
        boolean escalated,
        int resolutionAttempts
) {}