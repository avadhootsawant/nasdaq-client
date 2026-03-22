package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;
import quickfix.field.*;
import quickfix.fix42.ExecutionReport;


/**
 * Builds and sends NASDAQ FIX Trade Report messages via QuickFIX/J.
 *
 * All NASDAQ application messages use MsgType=8 (ExecutionReport).
 * Tag 856 (TradeReportType) identifies the sub-type:
 *   0 = Entry/Submit    (this class — section 4.3.1.1)
 *   2 = Accept          (section 4.3.1.2)
 *   7 = Break           (section 4.3.1.2)
 *   6 = Cancel          (section 4.3.1.2)
 *   3 = Decline         (section 4.3.1.2)
 *   8 = Error           (section 4.3.1.2)
 *
 * After sending an Entry, listen for the TYEN acknowledgement in
 * {@link NasdaqFixApplication#fromApp} to obtain the ACT Control Number (tag 880).
 * That control number is required for subsequent Accept/Break/Cancel/Error messages.
 */
public class TradeReportSender {

    private static final Logger log = LoggerFactory.getLogger(TradeReportSender.class);

    /**
     * Sends a Trade Entry (submit) message to the Nasdaq FIX gateway.
     *
     * @param entry     trade report data built via {@link TradeReportEntry.Builder}
     * @param sessionId active QuickFIX/J session (obtained from {@link NasdaqFixApplication#getSessionId()})
     * @throws SessionNotFound if the FIX session does not exist
     */
    public static void sendEntry(TradeReportEntry entry, SessionID sessionId) throws SessionNotFound {
        ExecutionReport msg = buildEntryMessage(entry);
        Session.sendToTarget(msg, sessionId);
        log.info("Trade entry sent — TradeReportID: {}  Symbol: {}  Side: {}  Qty: {}  Price: {}  PartyRole: {}",
                entry.tradeReportId, entry.symbol, entry.side,
                entry.quantity, entry.price, entry.partyRole);
    }

    /**
     * Sends an Accept message (Function A, TradeReportType=2) for a previously
     * received alleged trade. The actControlNumber comes from tag 880 of the TYAL notice.
     *
     * @param entry          trade data echoing the original entry terms
     * @param actControlNumber tag 880 (TrdMatchID) from the TYAL notification
     * @param sessionId      active session
     */
    public static void sendAccept(TradeReportEntry entry, String actControlNumber,
                                  SessionID sessionId) throws SessionNotFound {
        ExecutionReport msg = buildBaseMessage(entry);
        msg.setField(new IntField(856, 2));                         // TradeReportType = accept
        msg.setField(new StringField(880, actControlNumber));       // ACT Control Number
        if (entry.contraTradePA != null && !entry.contraTradePA.isBlank())
            msg.setField(new StringField(9862, entry.contraTradePA)); // required on Accept
        Session.sendToTarget(msg, sessionId);
        log.info("Accept sent — ACT#: {}  TradeReportID: {}", actControlNumber, entry.tradeReportId);
    }

    /**
     * Sends a Cancel message (Function C, TradeReportType=6) for a trade not yet locked in.
     *
     * @param entry          trade data
     * @param actControlNumber tag 880 from the original TYEN acknowledgement
     * @param tradeReportRefId tag 572 — value of tag 571 from the original entry
     * @param sessionId       active session
     */
    public static void sendCancel(TradeReportEntry entry, String actControlNumber,
                                  String tradeReportRefId, SessionID sessionId) throws SessionNotFound {
        ExecutionReport msg = buildBaseMessage(entry);
        msg.setField(new IntField(856, 6));                          // TradeReportType = cancel
        msg.setField(new StringField(880, actControlNumber));
        msg.setField(new StringField(572, tradeReportRefId));        // TradeReportRefID
        Session.sendToTarget(msg, sessionId);
        log.info("Cancel sent — ACT#: {}  TradeReportID: {}", actControlNumber, entry.tradeReportId);
    }

    /**
     * Sends a Break message (Function B, TradeReportType=7) for a locked-in trade.
     * Both sides must submit a Break before the trade is actually broken.
     */
    public static void sendBreak(TradeReportEntry entry, String actControlNumber,
                                 String tradeReportRefId, SessionID sessionId) throws SessionNotFound {
        ExecutionReport msg = buildBaseMessage(entry);
        msg.setField(new IntField(856, 7));                          // TradeReportType = locked-in trade break
        msg.setField(new StringField(880, actControlNumber));
        msg.setField(new StringField(572, tradeReportRefId));
        Session.sendToTarget(msg, sessionId);
        log.info("Break sent — ACT#: {}  TradeReportID: {}", actControlNumber, entry.tradeReportId);
    }

    /**
     * Sends a Decline message (Function D, TradeReportType=3).
     */
    public static void sendDecline(TradeReportEntry entry, String actControlNumber,
                                   String tradeReportRefId, SessionID sessionId) throws SessionNotFound {
        ExecutionReport msg = buildBaseMessage(entry);
        msg.setField(new IntField(856, 3));                          // TradeReportType = decline
        msg.setField(new StringField(880, actControlNumber));
        msg.setField(new StringField(572, tradeReportRefId));
        Session.sendToTarget(msg, sessionId);
        log.info("Decline sent — ACT#: {}  TradeReportID: {}", actControlNumber, entry.tradeReportId);
    }

    // ── Message builders ─────────────────────────────────────────────────────

    /**
     * Builds a complete Trade Entry (submit) FIX 4.2 ExecutionReport for NASDAQ.
     * Tag layout per spec section 4.3.1.1.
     */
    static ExecutionReport buildEntryMessage(TradeReportEntry e) {
        ExecutionReport msg = buildBaseMessage(e);

        // Tag 856: TradeReportType = 0 (submit/new entry)
        msg.setField(new IntField(856, 0));

        // ── Entry-specific optional fields ────────────────────────────────────

        if (e.tradeDate != null && !e.tradeDate.isBlank())
            msg.setField(new StringField(75, e.tradeDate));          // Tag 75: TradeDate YYYYMMDD

        if (e.tradeCondition != null && !e.tradeCondition.isBlank())
            msg.setField(new StringField(277, e.tradeCondition));    // Tag 277: TradeCondition

        if (e.relatedMarketCenter != null && !e.relatedMarketCenter.isBlank())
            msg.setField(new StringField(9277, e.relatedMarketCenter)); // Tag 9277: RelatedMarketCenter

        if (e.contraClearingAcct != null && !e.contraClearingAcct.isBlank())
            msg.setField(new StringField(9863, e.contraClearingAcct)); // Tag 9863: ContraClearingAcct

        if (e.contraTradePA != null && !e.contraTradePA.isBlank())
            msg.setField(new StringField(9862, e.contraTradePA));    // Tag 9862: ContraTradePA

        if (e.shortSaleIndicator != null && !e.shortSaleIndicator.isBlank())
            msg.setField(new StringField(22024, e.shortSaleIndicator)); // Tag 22024: ShortSaleIndicator

        if (e.memo != null && !e.memo.isBlank()) {
            // Tag 5149: Memo; spec says limit to 10 chars for ACT
            String memo = e.memo.substring(0, Math.min(e.memo.length(), 10));
            msg.setField(new StringField(5149, memo));
        }

        return msg;
    }

    /**
     * Builds the common base ExecutionReport fields shared by Entry, Accept,
     * Cancel, Break, and Decline messages (spec sections 4.3.1.1 and 4.3.1.2).
     */
    private static ExecutionReport buildBaseMessage(TradeReportEntry e) {
        // FIX 4.2 ExecutionReport constructor sets the standard required fields:
        //   tag 37 (OrderID), tag 17 (ExecID), tag 20 (ExecTransType),
        //   tag 150 (ExecType), tag 39 (OrdStatus), tag 55 (Symbol),
        //   tag 54 (Side), tag 151 (LeavesQty), tag 14 (CumQty), tag 6 (AvgPx)
        ExecutionReport msg = new ExecutionReport(
                new OrderID(e.orderId),                    // Tag 37 — your reference or "0"
                new ExecID(e.execId),                      // Tag 17 — your reference or "0"
                new ExecTransType(ExecTransType.NEW),      // Tag 20 = 0 (New)
                new ExecType(ExecType.TRADE),              // Tag 150 = 'F' (trade report per Nasdaq spec)
                new OrdStatus(OrdStatus.NEW),              // Tag 39 = 0 (as required by Nasdaq spec)
                new Symbol(e.symbol),                      // Tag 55 — base ticker
                new Side(e.side),                          // Tag 54 — '1'/'2'/'8'
                new LeavesQty(0),                          // Tag 151 = 0 (as required by Nasdaq spec)
                new CumQty(e.quantity),                    // Tag 14 — shares
                new AvgPx(e.price.doubleValue())           // Tag 6  — price
        );

        // Tag 60: TransactTime — execution time in UTC (QFJ 3.x takes LocalDateTime directly)
        msg.setField(new TransactTime(e.transactTime));

        // Tag 571: TradeReportID — unique per day per connector; max 20 chars
        msg.setField(new StringField(571, e.tradeReportId));

        // Tag 452: PartyRole — 7=executing firm, 17=contra firm (FIX44 tag used in NASDAQ FIX42)
        msg.setField(new IntField(452, e.partyRole));

        // Tag 423: PriceType — 98=decimal unit price, 99=contract amount
        msg.setField(new IntField(423, e.priceType));

        // Tag 829: TrdSubType — 0=no TTX, 1=trade-through exemption (FIX44 tag)
        msg.setField(new IntField(829, Character.getNumericValue(e.trdSubType)));

        // Tag 577: ClearingInstruction — 0=FINRA clear, 11=QSR, 97=no clear, etc.
        msg.setField(new IntField(577, e.clearingInstruction));

        // Tag 5080: AsOfIndicator — 'N'=T-day original, 'Y'=as-of/T+n (NASDAQ custom tag)
        msg.setField(new CharField(5080, e.asOfIndicator));

        // Tag 9854: OverrideFlag — 'Y'=override, 'N'=no override (NASDAQ custom tag)
        msg.setField(new CharField(9854, e.overrideFlag));

        // Tag 852: PublishTrdIndicator — 'Y'=report to tape, 'N'=no tape
        // Note: PartyRole=17 (contra) MUST be 'N' per spec section 2.1
        msg.setField(new CharField(852, e.publishTrdIndicator));

        // Tag 528: OrderCapacity — 'P'=principal, 'A'=agent, 'R'=riskless principal
        msg.setField(new CharField(528, e.orderCapacity));

        // Tag 375: ContraBroker — contra MPID; required when side='8' (cross)
        if (e.contraBroker != null && !e.contraBroker.isBlank())
            msg.setField(new StringField(375, e.contraBroker));

        // Tag 440: ClearingAccount — 4-digit clearing firm number
        if (e.clearingAccount != null && !e.clearingAccount.isBlank())
            msg.setField(new StringField(440, e.clearingAccount));

        // Tag 65: SymbolSfx — additional security info (preferred, warrants, etc.)
        if (e.symbolSfx != null && !e.symbolSfx.isBlank())
            msg.setField(new StringField(65, e.symbolSfx));

        return msg;
    }
}