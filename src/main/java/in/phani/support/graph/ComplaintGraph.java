package in.phani.support.graph;

import in.phani.support.graph.nodes.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.checkpoint.PostgresSaver;
import org.bsc.langgraph4j.spring.ai.serializer.jackson.SpringAIJacksonStateSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ComplaintGraph {

    private static final String TRIAGE           = "triage";
    private static final String FETCH_ORDER      = "fetch_order";
    private static final String FETCH_CUSTOMER   = "fetch_customer";
    private static final String INVESTIGATE      = "investigate";
    private static final String DRAFT_RESOLUTION = "draft_resolution";
    private static final String HUMAN_APPROVAL   = "human_approval";
    private static final String SEND_RESOLUTION  = "send_resolution";
    private static final String ESCALATE         = "escalate";

    private final TriageNode               triageNode;
    private final FetchOrderNode           fetchOrderNode;
    private final FetchCustomerHistoryNode fetchCustomerHistoryNode;
    private final InvestigateNode          investigateNode;
    private final DraftResolutionNode      draftResolutionNode;
    private final HumanApprovalNode        humanApprovalNode;
    private final SendResolutionNode       sendResolutionNode;
    private final EscalateNode             escalateNode;
    private final PostgresSaver            postgresSaver;
    private final SpringAIJacksonStateSerializer<ComplaintState> stateSerializer;

    @Bean
    public CompiledGraph<ComplaintState> compiledGraph() throws GraphStateException {


        return new StateGraph<>(ComplaintState.SCHEMA, stateSerializer)

                // ── Nodes ────────────────────────────────────────────
                .addNode(TRIAGE,           node_async(triageNode))
                .addNode(FETCH_ORDER,      node_async(fetchOrderNode))
                .addNode(FETCH_CUSTOMER,   node_async(fetchCustomerHistoryNode))
                .addNode(INVESTIGATE,      node_async(investigateNode))
                .addNode(DRAFT_RESOLUTION, node_async(draftResolutionNode))
                .addNode(HUMAN_APPROVAL,   node_async(humanApprovalNode))
                .addNode(SEND_RESOLUTION,  node_async(sendResolutionNode))
                .addNode(ESCALATE,         node_async(escalateNode))

                // ── Entry point ───────────────────────────────────────
                .addEdge(START, TRIAGE)

                // ── Triage → parallel fetch ───────────────────────────
                .addEdge(TRIAGE, FETCH_ORDER)
                .addEdge(TRIAGE, FETCH_CUSTOMER)

                // ── Both fetches → investigate ────────────────────────
                .addEdge(FETCH_ORDER,    INVESTIGATE)
                .addEdge(FETCH_CUSTOMER, INVESTIGATE)

                // ── Investigate → conditional branch ──────────────────
                .addConditionalEdges(INVESTIGATE,
                        edge_async(this::afterInvestigation),
                        Map.of(
                                DRAFT_RESOLUTION, DRAFT_RESOLUTION,
                                ESCALATE,         ESCALATE
                        ))

                // ── Draft → human approval ────────────────────────────
                .addEdge(DRAFT_RESOLUTION, HUMAN_APPROVAL)

                // ── Human approval → conditional branch ───────────────
                .addConditionalEdges(HUMAN_APPROVAL,
                        edge_async(this::afterHumanApproval),
                        Map.of(
                                SEND_RESOLUTION, SEND_RESOLUTION,
                                DRAFT_RESOLUTION, DRAFT_RESOLUTION,
                                ESCALATE,         ESCALATE
                        ))

                // ── Terminal nodes ────────────────────────────────────
                .addEdge(SEND_RESOLUTION, END)
                .addEdge(ESCALATE,        END)

                .compile(CompileConfig.builder()
                        .checkpointSaver(postgresSaver)
                        .interruptBefore(HUMAN_APPROVAL)
                        .build());
    }

    // ── Conditional edge functions ─────────────────────────────────────

    private String afterInvestigation(ComplaintState state) {
        var resolvable = state.resolvable().orElse(false);
        log.debug("[GRAPH] afterInvestigation: resolvable={}", resolvable);
        return resolvable ? DRAFT_RESOLUTION : ESCALATE;
    }

    private String afterHumanApproval(ComplaintState state) {
        var status = state.approvalStatus().orElse("");
        var attempts = state.resolutionAttempts();
        log.debug("[GRAPH] afterHumanApproval: status={} attempts={}", status, attempts);

        if ("APPROVED".equals(status)) return SEND_RESOLUTION;
        if ("REJECTED".equals(status) && attempts < 3) return DRAFT_RESOLUTION;
        return ESCALATE;
    }
}