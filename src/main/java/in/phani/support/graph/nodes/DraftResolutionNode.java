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
public class DraftResolutionNode implements NodeAction<ComplaintState> {

    private final ChatClient chatClient;

    private static final String PROMPT = """
            You are a customer support agent for an e-commerce company.
            Draft a professional, empathetic response to the following customer complaint.
            
            COMPLAINT:
            %s
            
            INVESTIGATION FINDINGS:
            %s
            
            ORDER DETAILS:
            %s
            
            CUSTOMER TIER: %s
            ATTEMPT NUMBER: %d
            
            %s
            
            Write a response that:
            - Addresses the customer by name if known
            - Acknowledges their frustration
            - Explains what happened
            - States clearly what action will be taken
            - Gives a realistic timeline
            - Is professional but warm in tone
            - Is concise (3-4 paragraphs maximum)
            """;

    private static final String RETRY_CONTEXT = """
            PREVIOUS RESPONSE WAS REJECTED. Feedback: %s
            Please revise your response addressing the feedback above.
            """;

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        var attempt = state.resolutionAttempts() + 1;
        log.debug("[DRAFT_RESOLUTION] Drafting resolution attempt {}", attempt);

        var retryContext = state.rejectionFeedback()
                .map(RETRY_CONTEXT::formatted)
                .orElse("");

        var customerTier = state.customerHistory()
                .map(h -> h.contains("PLATINUM") ? "PLATINUM" :
                        h.contains("GOLD") ? "GOLD" :
                        h.contains("SILVER") ? "SILVER" : "BRONZE")
                .orElse("BRONZE");

        var response = chatClient.prompt()
                .user(PROMPT.formatted(
                        state.complaintText().orElse(""),
                        state.investigationNotes().orElse(""),
                        state.orderDetails().orElse(""),
                        customerTier,
                        attempt,
                        retryContext
                ))
                .call()
                .content();

        log.debug("[DRAFT_RESOLUTION] Draft ready (attempt {})", attempt);

        return Map.of(
                ComplaintState.PROPOSED_RESOLUTION, response,
                ComplaintState.RESOLUTION_ATTEMPTS, attempt,
                ComplaintState.APPROVAL_STATUS, ComplaintState.ApprovalStatus.PENDING.name()
        );
    }
}