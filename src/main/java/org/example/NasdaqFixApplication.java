package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * QuickFIX/J Application implementation for the NASDAQ FIX Trade Reporting gateway.
 *
 * Handles session lifecycle (logon/logout) and processes inbound notifications
 * from Nasdaq (TYEN, CYEN, TCBK, etc.) as described in spec section 4.3.2.
 *
 * All Nasdaq application messages use MsgType=8 (ExecutionReport).
 * Tag 58 (Text) in outbound messages contains the Nasdaq message name (e.g. "TYEN").
 * Tag 856 (TradeReportType) and tag 880 (TrdMatchID / ACT Control Number) identify
 * the trade and its status.
 */
public class NasdaqFixApplication implements Application {

    private static final Logger log = LoggerFactory.getLogger(NasdaqFixApplication.class);

    private final CountDownLatch logonLatch = new CountDownLatch(1);
    private volatile SessionID sessionId;

    @Override
    public void onCreate(SessionID sessionId) {
        log.info("FIX session created: {}", sessionId);
    }

    @Override
    public void onLogon(SessionID sessionId) {
        log.info("Logged on to Nasdaq FIX: {}", sessionId);
        this.sessionId = sessionId;
        logonLatch.countDown();
    }

    @Override
    public void onLogout(SessionID sessionId) {
        log.info("Logged out from Nasdaq FIX: {}", sessionId);
    }

    @Override
    public void toAdmin(Message message, SessionID sessionId) {
        // Called before each outbound admin message (Logon, Heartbeat, etc.)
        log.debug("Outbound admin: {}", message);
    }

    @Override
    public void fromAdmin(Message message, SessionID sessionId)
            throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, RejectLogon {
        // Called for each inbound admin message (Logon ack, Heartbeat, Reject, etc.)
        log.debug("Inbound admin: {}", message);
    }

    @Override
    public void toApp(Message message, SessionID sessionId) throws DoNotSend {
        log.debug("Outbound app: {}", message);
    }

    /**
     * Handles inbound application messages from Nasdaq (section 4.3.2).
     *
     * Key outbound message types identified by tag 58 (Text):
     *   TYEN/CYEN  - Trade Entry Notification (ACK to our entry; contains ACT Control# in tag 880)
     *   TYAL/CYAL  - Entry Notification to Alleged Firm
     *   TCLK/CCLK  - Locked-in Notification (M1 match completed)
     *   TCBK/CCBK  - Break Notification
     *   TCAN/CCAN  - Cancel Notification
     *   TCDE/CCDE  - Decline Notification
     *   TCER/CCER  - Error Notification
     */
    @Override
    public void fromApp(Message message, SessionID sessionId)
            throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {

        String msgName      = fieldOrEmpty(message, 58);   // Nasdaq message name (TYEN, CYEN, etc.)
        String trdMatchId   = fieldOrEmpty(message, 880);  // ACT Control Number
        String reportType   = fieldOrEmpty(message, 856);  // TradeReportType
        String tradeReportId = fieldOrEmpty(message, 571); // echo of our TradeReportID
        String symbol       = fieldOrEmpty(message, 55);
        String execType     = fieldOrEmpty(message, 150);

        log.info("Nasdaq notification | msg={} reportType={} symbol={} trdMatchId(ACT#)={} tradeReportId={}",
                msgName, reportType, symbol, trdMatchId, tradeReportId);

        // Route to specific handlers based on Nasdaq message name
        switch (msgName) {
            case "TYEN", "CYEN" -> handleTradeEntryNotification(message, trdMatchId, tradeReportId);
            case "TYAL", "CYAL" -> log.info("Alleged notification received for ACT# {}", trdMatchId);
            case "TCLK", "CCLK" -> log.info("Trade LOCKED IN - ACT# {}", trdMatchId);
            case "TCBK", "CCBK" -> log.warn("Trade BREAK notification - ACT# {}", trdMatchId);
            case "TCAN", "CCAN" -> log.warn("Trade CANCELLED - ACT# {}", trdMatchId);
            case "TCDE", "CCDE" -> log.warn("Trade DECLINED - ACT# {}", trdMatchId);
            case "TCER", "CCER" -> log.error("Trade ERROR notification - ACT# {}", trdMatchId);
            default              -> log.info("Unhandled Nasdaq message type: {} raw={}", msgName, message);
        }
    }

    private void handleTradeEntryNotification(Message msg, String trdMatchId, String tradeReportId) {
        // Tag 880 contains the Nasdaq-assigned ACT Control Number
        // This must be stored and used in any subsequent Accept/Break/Cancel/Error messages (tag 880)
        log.info("Trade entry acknowledged - ACT Control# (tag 880): {}  TradeReportID (tag 571): {}",
                trdMatchId, tradeReportId);
    }

    private String fieldOrEmpty(Message message, int tag) {
        try {
            return message.getString(tag);
        } catch (FieldNotFound e) {
            return "";
        }
    }

    /**
     * Blocks until logon completes or the timeout elapses.
     * @return true if logged on within the timeout, false otherwise
     */
    public boolean awaitLogon(long timeout, TimeUnit unit) throws InterruptedException {
        return logonLatch.await(timeout, unit);
    }

    public SessionID getSessionId() {
        return sessionId;
    }
}
