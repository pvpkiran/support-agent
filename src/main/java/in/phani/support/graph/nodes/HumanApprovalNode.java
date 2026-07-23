package in.phani.support.graph.nodes;

import in.phani.support.graph.ComplaintState;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class HumanApprovalNode implements NodeAction<ComplaintState> {

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        log.debug("[HUMAN_APPROVAL] Waiting for human approval on complaint {}",
                state.complaintId().orElse("unknown"));

        // If already reviewed (APPROVED or REJECTED), return empty update
        // so the existing approval status is preserved for edge routing
        var existingStatus = state.approvalStatus().orElse("");
        if ("APPROVED".equals(existingStatus) || "REJECTED".equals(existingStatus)) {
            return Map.of();
        }

        return Map.of(
                ComplaintState.APPROVAL_STATUS, ComplaintState.ApprovalStatus.PENDING.name()
        );
    }
}