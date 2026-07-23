package in.phani.support.graph;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.Map;
import java.util.Optional;

public class ComplaintState extends AgentState {

    public static final String COMPLAINT_ID         = "complaintId";
    public static final String CUSTOMER_EMAIL       = "customerEmail";
    public static final String COMPLAINT_TEXT       = "complaintText";
    public static final String COMPLAINT_TYPE       = "complaintType";
    public static final String URGENCY              = "urgency";
    public static final String ORDER_DETAILS        = "orderDetails";
    public static final String CUSTOMER_HISTORY     = "customerHistory";
    public static final String INVESTIGATION_NOTES  = "investigationNotes";
    public static final String RESOLVABLE           = "resolvable";
    public static final String PROPOSED_RESOLUTION  = "proposedResolution";
    public static final String RESOLUTION_ATTEMPTS  = "resolutionAttempts";
    public static final String APPROVAL_STATUS      = "approvalStatus";
    public static final String REJECTION_FEEDBACK   = "rejectionFeedback";
    public static final String FINAL_RESPONSE       = "finalResponse";
    public static final String ESCALATED            = "escalated";

    public enum ComplaintType { ORDER_STATUS, RETURN_REQUEST, DELIVERY_ISSUE, OTHER }
    public enum Urgency { LOW, MEDIUM, HIGH, CRITICAL }
    public enum ApprovalStatus { PENDING, APPROVED, REJECTED }

    // last-write-wins reducer — no default supplier so initialDataFromSchema skips these entries
    private static <T> Channel<T> lastWrite() {
        return Channels.base((old, next) -> next);
    }

    public static final Map<String, Channel<?>> SCHEMA = Map.ofEntries(
            Map.entry(COMPLAINT_ID,        lastWrite()),
            Map.entry(CUSTOMER_EMAIL,      lastWrite()),
            Map.entry(COMPLAINT_TEXT,      lastWrite()),
            Map.entry(COMPLAINT_TYPE,      lastWrite()),
            Map.entry(URGENCY,             lastWrite()),
            Map.entry(ORDER_DETAILS,       lastWrite()),
            Map.entry(CUSTOMER_HISTORY,    lastWrite()),
            Map.entry(INVESTIGATION_NOTES, lastWrite()),
            Map.entry(RESOLVABLE,          lastWrite()),
            Map.entry(PROPOSED_RESOLUTION, lastWrite()),
            Map.entry(RESOLUTION_ATTEMPTS, lastWrite()),
            Map.entry(APPROVAL_STATUS,     lastWrite()),
            Map.entry(REJECTION_FEEDBACK,  lastWrite()),
            Map.entry(FINAL_RESPONSE,      lastWrite()),
            Map.entry(ESCALATED,           lastWrite())
    );

    public ComplaintState(Map<String, Object> initData) {
        super(initData);
    }

    public Optional<String> complaintId()        { return value(COMPLAINT_ID); }
    public Optional<String> customerEmail()      { return value(CUSTOMER_EMAIL); }
    public Optional<String> complaintText()      { return value(COMPLAINT_TEXT); }
    public Optional<String> complaintType()      { return value(COMPLAINT_TYPE); }
    public Optional<String> urgency()            { return value(URGENCY); }
    public Optional<String> orderDetails()       { return value(ORDER_DETAILS); }
    public Optional<String> customerHistory()    { return value(CUSTOMER_HISTORY); }
    public Optional<String> investigationNotes() { return value(INVESTIGATION_NOTES); }
    public Optional<Boolean> resolvable()        { return value(RESOLVABLE); }
    public Optional<String> proposedResolution() { return value(PROPOSED_RESOLUTION); }
    public Optional<String> approvalStatus()     { return value(APPROVAL_STATUS); }
    public Optional<String> rejectionFeedback()  { return value(REJECTION_FEEDBACK); }
    public Optional<String> finalResponse()      { return value(FINAL_RESPONSE); }
    public Optional<Boolean> escalated()         { return value(ESCALATED); }

    public int resolutionAttempts() {
        return this.<Integer>value(RESOLUTION_ATTEMPTS).orElse(0);
    }
}