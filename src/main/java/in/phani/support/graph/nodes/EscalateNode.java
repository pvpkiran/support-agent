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
public class EscalateNode implements NodeAction<ComplaintState> {

    private final ChatClient chatClient;

    private static final String PROMPT = """
            Generate a brief escalation summary for a human support agent.
            
            COMPLAINT: %s
            COMPLAINT TYPE: %s
            URGENCY: %s
            INVESTIGATION NOTES: %s
            ORDER DETAILS: %s
            CUSTOMER PROFILE: %s
            
            Write a concise 3-5 sentence summary covering:
            1. What the customer's issue is
            2. What was investigated
            3. Why it couldn't be resolved automatically
            4. What the human agent should focus on first
            """;

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        log.info("[ESCALATE] Escalating complaint {} to human agent",
                state.complaintId().orElse("unknown"));

        var summary = chatClient.prompt()
                .user(PROMPT.formatted(
                        state.complaintText().orElse(""),
                        state.complaintType().orElse(""),
                        state.urgency().orElse(""),
                        state.investigationNotes().orElse(""),
                        state.orderDetails().orElse(""),
                        state.customerHistory().orElse("")
                ))
                .call()
                .content();

        return Map.of(
                ComplaintState.FINAL_RESPONSE, summary,
                ComplaintState.ESCALATED, true
        );
    }
}