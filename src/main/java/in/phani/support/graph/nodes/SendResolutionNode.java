package in.phani.support.graph.nodes;

import in.phani.support.graph.ComplaintState;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class SendResolutionNode implements NodeAction<ComplaintState> {

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        var email = state.customerEmail().orElse("unknown");
        var resolution = state.proposedResolution().orElse("");

        log.info("[SEND_RESOLUTION] Sending resolution to {} for complaint {}",
                email, state.complaintId().orElse("unknown"));
        log.debug("[SEND_RESOLUTION] Resolution: {}", resolution);

        // In production: call email service here
        return Map.of(
                ComplaintState.FINAL_RESPONSE, resolution,
                ComplaintState.ESCALATED, false
        );
    }
}