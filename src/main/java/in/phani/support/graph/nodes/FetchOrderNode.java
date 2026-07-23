package in.phani.support.graph.nodes;

import in.phani.support.graph.ComplaintState;
import in.phani.support.service.MockOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class FetchOrderNode implements NodeAction<ComplaintState> {

    private final MockOrderService orderService;

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        var email = state.customerEmail().orElseThrow();
        log.debug("[FETCH_ORDER] Looking up orders for {}", email);

        var orders = orderService.findAllByEmail(email);
        var summary = orders.isEmpty()
                ? "No orders found for this customer."
                : orders.stream()
                .map(orderService::summarise)
                .collect(Collectors.joining("\n---\n"));

        log.debug("[FETCH_ORDER] Found {} orders", orders.size());
        return Map.of(ComplaintState.ORDER_DETAILS, summary);
    }
}