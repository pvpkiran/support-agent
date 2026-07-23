package in.phani.support.api;

import in.phani.support.api.dto.ComplaintStatusResponse;
import in.phani.support.api.dto.ReviewDecisionRequest;
import in.phani.support.api.dto.SubmitComplaintRequest;
import in.phani.support.graph.ComplaintState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphInput;
import org.bsc.langgraph4j.RunnableConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final CompiledGraph<ComplaintState> compiledGraph;

    @PostMapping
    public ResponseEntity<ComplaintStatusResponse> submitComplaint(
            @RequestBody SubmitComplaintRequest request) throws Exception {

        var complaintId = UUID.randomUUID().toString();
        log.info("[API] Submitting complaint {} for {}", complaintId, request.customerEmail());

        var config = RunnableConfig.builder()
                .threadId(complaintId)
                .build();

        var initialState = Map.<String, Object>of(
                ComplaintState.COMPLAINT_ID,   complaintId,
                ComplaintState.CUSTOMER_EMAIL, request.customerEmail(),
                ComplaintState.COMPLAINT_TEXT, request.complaintText()
        );

        var result = compiledGraph.invoke(initialState, config);
        var state = result.orElseGet(() -> new ComplaintState(Map.of()));

        return ResponseEntity.ok(toResponse(complaintId, state));
    }

    @GetMapping("/{complaintId}")
    public ResponseEntity<ComplaintStatusResponse> getStatus(
            @PathVariable String complaintId) {

        var config = RunnableConfig.builder()
                .threadId(complaintId)
                .build();

        return compiledGraph.stateOf(config)
                .map(snapshot -> ResponseEntity.ok(toResponse(complaintId, snapshot.state())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{complaintId}/review")
    public ResponseEntity<ComplaintStatusResponse> reviewDecision(
            @PathVariable String complaintId,
            @RequestBody ReviewDecisionRequest request) throws Exception {

        log.info("[API] Review decision for {} approved={}", complaintId, request.approved());

        var config = RunnableConfig.builder()
                .threadId(complaintId)
                .build();

        var status = request.approved()
                ? ComplaintState.ApprovalStatus.APPROVED.name()
                : ComplaintState.ApprovalStatus.REJECTED.name();

        var updates = request.approved()
                ? Map.<String, Object>of(ComplaintState.APPROVAL_STATUS, status)
                : Map.<String, Object>of(
                ComplaintState.APPROVAL_STATUS,    status,
                ComplaintState.REJECTION_FEEDBACK, request.feedback());

        var updatedConfig = compiledGraph.updateState(config, updates);
        log.debug("[REVIEW] Updated config: threadId={} checkpointId={}",
                updatedConfig.threadId(), updatedConfig.checkPointId());

// Check state after update
        var stateAfterUpdate = compiledGraph.stateOf(updatedConfig);
        stateAfterUpdate.ifPresent(s ->
                log.debug("[REVIEW] State after update: approvalStatus={}",
                        s.state().approvalStatus().orElse("null")));
        var result = compiledGraph.invoke(GraphInput.resume(), updatedConfig);
        var state = result.orElseGet(() -> new ComplaintState(Map.of()));

        return ResponseEntity.ok(toResponse(complaintId, state));
    }

    private ComplaintStatusResponse toResponse(String complaintId, ComplaintState state) {
        var escalated = state.escalated().orElse(false);
        var finalResponse = state.finalResponse().orElse(null);

        var status = escalated ? "ESCALATED"
                : finalResponse != null ? "RESOLVED"
                  : "PENDING_REVIEW";

        return ComplaintStatusResponse.builder()
                .complaintId(complaintId)
                .status(status)
                .complaintType(state.complaintType().orElse(null))
                .urgency(state.urgency().orElse(null))
                .proposedResolution(state.proposedResolution().orElse(null))
                .finalResponse(finalResponse)
                .escalated(escalated)
                .resolutionAttempts(state.resolutionAttempts())
                .build();
    }
}