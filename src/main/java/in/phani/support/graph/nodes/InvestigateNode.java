package in.phani.support.graph.nodes;

import in.phani.support.graph.ComplaintState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvestigateNode implements NodeAction<ComplaintState> {

    private final ChatClient chatClient;

    private static final String PROMPT = """
            You are a senior customer support investigator for an e-commerce company.
            
            Analyse the following information and determine if this complaint can be resolved automatically.
            
            COMPLAINT:
            %s
            
            COMPLAINT TYPE: %s
            URGENCY: %s
            
            ORDER DETAILS:
            %s
            
            CUSTOMER PROFILE:
            %s
            
            Respond with ONLY three lines:
            Line 1: RESOLVABLE or UNRESOLVABLE
            Line 2: One sentence explanation of your decision
            Line 3: Recommended action (e.g. issue refund, resend order, escalate to logistics team)
            
            Rules:
            - UNRESOLVABLE if: customer is blacklisted, order is LOST with no tracking update in 7+ days,
              complaint requires physical investigation, or previous complaints > 4
            - RESOLVABLE if: standard return request, order status query, minor delay, clear resolution path exists
            """;

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        log.debug("[INVESTIGATE] Analysing complaint {}", state.complaintId().orElse("unknown"));

        var response = chatClient.prompt()
                .user(PROMPT.formatted(
                        state.complaintText().orElse(""),
                        state.complaintType().orElse("UNKNOWN"),
                        state.urgency().orElse("MEDIUM"),
                        state.orderDetails().orElse("No order details available."),
                        state.customerHistory().orElse("No customer profile available.")
                ))
                .call()
                .content();

        var lines = response.strip().split("\n");
        var resolvable = lines[0].strip().equalsIgnoreCase("RESOLVABLE");
        var notes = lines.length > 1 ? lines[1].strip() + (lines.length > 2 ? " " + lines[2].strip() : "") : response;

        log.debug("[INVESTIGATE] resolvable={} notes={}", resolvable, notes);

        return Map.of(
                ComplaintState.RESOLVABLE, resolvable,
                ComplaintState.INVESTIGATION_NOTES, notes
        );
    }
}