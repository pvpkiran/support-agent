package in.phani.support.graph.nodes;

import in.phani.support.graph.ComplaintState;
import in.phani.support.service.MockCustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class FetchCustomerHistoryNode implements NodeAction<ComplaintState> {

    private final MockCustomerService customerService;

    @Override
    public Map<String, Object> apply(ComplaintState state) throws Exception {
        var email = state.customerEmail().orElseThrow();
        log.debug("[FETCH_CUSTOMER] Looking up customer profile for {}", email);

        var customer = customerService.findByEmail(email);
        var summary = customer
                .map(customerService::summarise)
                .orElse("Unknown customer — no profile found.");

        log.debug("[FETCH_CUSTOMER] {}", summary);
        return Map.of(ComplaintState.CUSTOMER_HISTORY, summary);
    }
}