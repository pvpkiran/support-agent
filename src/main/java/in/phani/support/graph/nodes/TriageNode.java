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
            
            Rules:
            - CRITICAL: lost parcels, blacklisted customers with repeat issues, orders > €500 missing
            - HIGH: delayed orders, wrong items delivered, damaged goods
            - MEDIUM: return requests, order status queries on recent orders
            - LOW: general questions, minor complaints
            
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