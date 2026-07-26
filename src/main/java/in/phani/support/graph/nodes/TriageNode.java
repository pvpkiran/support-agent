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
public class TriageNode implements NodeAction<ComplaintState> {

    private final ChatClient chatClient;

    private static final String PROMPT = """
        You are a customer support triage agent for an e-commerce company.

        Analyse the following customer complaint and respond with ONLY two lines:
        Line 1: complaint type — one of: ORDER_STATUS, RETURN_REQUEST, DELIVERY_ISSUE, OTHER
        Line 2: urgency level — one of: LOW, MEDIUM, HIGH, CRITICAL

        COMPLAINT TYPE rules:
        - ORDER_STATUS: customer asking where their order is, when it will arrive, tracking queries
        - RETURN_REQUEST: customer wants to return an item, request a refund or exchange for a delivered item
        - DELIVERY_ISSUE: wrong item delivered, item damaged in transit, missing items from order, lost parcel, delayed delivery
        - OTHER: billing questions, account issues, general feedback

        URGENCY rules:
        - CRITICAL: parcel confirmed lost, order value > €500 damaged or missing, blacklisted customer
        - HIGH: wrong item delivered, item damaged in transit, missing item from order, significant delay (3+ days late)
        - MEDIUM: return or refund request for delivered item, order delayed but within expected window, minor damage
        - LOW: general order status query with no urgency, change-of-mind return, question with no time pressure

        Customer complaint:
        %s

        Respond with exactly two lines, nothing else.
        """;

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        var complaintText = state.complaintText().orElseThrow();
        log.debug("[TRIAGE] Classifying complaint: {}", complaintText);

        var response = chatClient.prompt()
                .user(PROMPT.formatted(complaintText))
                .call()
                .content();

        var lines = response.strip().split("\n");
        var complaintType = lines[0].strip();
        var urgency = lines[1].strip();

        log.debug("[TRIAGE] type={} urgency={}", complaintType, urgency);

        return Map.of(
                ComplaintState.COMPLAINT_TYPE, complaintType,
                ComplaintState.URGENCY, urgency
        );
    }
}