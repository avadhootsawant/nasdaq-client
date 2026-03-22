package org.example;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Immutable value object for a NASDAQ FIX Trade Report Entry message.
 *
 * Field names and tag numbers correspond to the NASDAQ FIX Trade Reporting
 * Programming Specification Version 2026-01, section 4.3.1.1 (Entry).
 *
 * All application messages use MsgType=8 (ExecutionReport).
 * Tag 856 (TradeReportType) = 0 identifies this as a new trade entry (submit).
 *
 * Use the static {@link Builder} for construction:
 * <pre>
 *   TradeReportEntry entry = new TradeReportEntry.Builder()
 *       .tradeReportId("TRD00000001")
 *       .symbol("AAPL")
 *       .side('1')                    // 1=buy
 *       .quantity(100)
 *       .price(new BigDecimal("185.50"))
 *       .contraBroker("ABCD")
 *       .build();
 * </pre>
 */
public final class TradeReportEntry {

    // ── Required / Nasdaq-required (Y or Q in spec) ──────────────────────────

    /** Tag 571: unique identifier per day per connector; max 20 alphanumeric chars. */
    public final String tradeReportId;

    /** Tag 55: base ticker symbol (e.g. "AAPL"). */
    public final String symbol;

    /** Tag 54: '1'=buy  '2'=sell  '8'=cross. Cross requires contraBroker. */
    public final char side;

    /** Tag 14 (CumQty): shares bought/sold; max 8 digits. */
    public final long quantity;

    /** Tag 6 (AvgPx): trade price. Format controlled by priceType. */
    public final BigDecimal price;

    /** Tag 423 (PriceType): 98=decimal unit price  99=contract amount. */
    public final int priceType;

    /**
     * Tag 452 (PartyRole): 7=executing firm  17=contra firm.
     * Contra-party trades (452=17) must have publishTrdIndicator='N' per spec section 2.1.
     */
    public final int partyRole;

    /**
     * Tag 577 (ClearingInstruction):
     *   0=FINRA clear  10=FINRA AGU lock-in  11=QSR clear
     *   92=Nasdaq QSR for clearing  93=Nasdaq AGU for clearing
     *   97=no clear  98=QSR no clear  95=no clear/risk update only
     */
    public final int clearingInstruction;

    /** Tag 829 (TrdSubType): '0'=no trade-through exemption  '1'=TTX. */
    public final char trdSubType;

    /** Tag 5080 (AsOfIndicator): 'N'=T-day (same-day original)  'Y'=as-of (T+n). */
    public final char asOfIndicator;

    /** Tag 9854 (OverrideFlag): 'Y'=override  'N'=no override. */
    public final char overrideFlag;

    /** Tag 60 (TransactTime): execution time expressed in UTC. */
    public final LocalDateTime transactTime;

    // ── Optional ─────────────────────────────────────────────────────────────

    /** Tag 65 (SymbolSfx): additional security info in CQS or TMTR format (e.g. ".PRB"). */
    public final String symbolSfx;

    /** Tag 75 (TradeDate): YYYYMMDD in Eastern Time. Null = current day. Required for T+2+. */
    public final String tradeDate;

    /**
     * Tag 375 (ContraBroker): contra party MPID.
     * Required when side='8' (cross). Blank = customer trade with non-FINRA member.
     */
    public final String contraBroker;

    /** Tag 440 (ClearingAccount): 4-digit clearing firm number. Defaults to firm profile. */
    public final String clearingAccount;

    /**
     * Tag 277 (TradeCondition): space-delimited list of trade modifiers.
     * Examples: "0" (regular/T+1), "5" (pre/post-market .T), "2" (FINRA self-help).
     * See spec section 4.3.1.1 for full list.
     */
    public final String tradeCondition;

    /** Tag 17 (ExecID): your reference number or "0". Not validated by Nasdaq. */
    public final String execId;

    /** Tag 37 (OrderID): your reference number or "0". Not validated by Nasdaq. */
    public final String orderId;

    /** Tag 852 (PublishTrdIndicator): 'Y'=report to tape (default)  'N'=do not report to tape. */
    public final char publishTrdIndicator;

    /**
     * Tag 22024 (ShortSaleIndicator): 'S'=sold short  'E'=sold short exempt.
     * Required for short sale reporting (replaces deprecated tag 853).
     */
    public final String shortSaleIndicator;

    /**
     * Tag 528 (OrderCapacity): 'P'=principal  'A'=agent  'R'=riskless principal.
     * Firms must submit on all trade reports per spec.
     */
    public final char orderCapacity;

    /** Tag 5149 (Memo): user memo; max 10 characters for ACT messaging. */
    public final String memo;

    /**
     * Tag 9277 (RelatedMarketCenter): required for step-outs, reversals, non-tape,
     * and riskless principal transactions submitted to TRF.
     * Values: 'Q'=Nasdaq, 'N'=NYSE, '1'=FINRA/Nasdaq TRF Carteret, etc.
     */
    public final String relatedMarketCenter;

    /**
     * Tag 9863 (ContraClearingAcct): clearing account of the contra party.
     * Defaults to contra firm profile if absent.
     */
    public final String contraClearingAcct;

    /** Tag 9862 (ContraTradePA): 'P'=principal 'A'=agent 'R'=riskless. Required on non-match-eligible trades. */
    public final String contraTradePA;

    private TradeReportEntry(Builder b) {
        this.tradeReportId        = b.tradeReportId;
        this.symbol               = b.symbol;
        this.side                 = b.side;
        this.quantity             = b.quantity;
        this.price                = b.price;
        this.priceType            = b.priceType;
        this.partyRole            = b.partyRole;
        this.clearingInstruction  = b.clearingInstruction;
        this.trdSubType           = b.trdSubType;
        this.asOfIndicator        = b.asOfIndicator;
        this.overrideFlag         = b.overrideFlag;
        this.transactTime         = b.transactTime;
        this.symbolSfx            = b.symbolSfx;
        this.tradeDate            = b.tradeDate;
        this.contraBroker         = b.contraBroker;
        this.clearingAccount      = b.clearingAccount;
        this.tradeCondition       = b.tradeCondition;
        this.execId               = b.execId;
        this.orderId              = b.orderId;
        this.publishTrdIndicator  = b.publishTrdIndicator;
        this.shortSaleIndicator   = b.shortSaleIndicator;
        this.orderCapacity        = b.orderCapacity;
        this.memo                 = b.memo;
        this.relatedMarketCenter  = b.relatedMarketCenter;
        this.contraClearingAcct   = b.contraClearingAcct;
        this.contraTradePA        = b.contraTradePA;
    }

    // ── Builder ───────────────────────────────────────────────────────────────

    public static final class Builder {

        // Required — no defaults
        private String tradeReportId;
        private String symbol;
        private char   side;
        private long   quantity;
        private BigDecimal price;

        // Required — sensible defaults
        private int     priceType           = 98;    // decimal unit price
        private int     partyRole           = 7;     // executing firm
        private int     clearingInstruction = 0;     // FINRA clear
        private char    trdSubType          = '0';   // no TTX
        private char    asOfIndicator       = 'N';   // T-day (same-day)
        private char    overrideFlag        = 'N';   // no override
        private LocalDateTime transactTime  = LocalDateTime.now(ZoneOffset.UTC);

        // Optional
        private String symbolSfx;
        private String tradeDate            = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        private String contraBroker;
        private String clearingAccount;
        private String tradeCondition       = "0";   // regular (T+1 settlement per spec)
        private String execId               = "0";
        private String orderId              = "0";
        private char   publishTrdIndicator  = 'Y';   // report to tape
        private String shortSaleIndicator;
        private char   orderCapacity        = 'P';   // principal
        private String memo;
        private String relatedMarketCenter;
        private String contraClearingAcct;
        private String contraTradePA;

        public Builder tradeReportId(String v)         { this.tradeReportId = v;        return this; }
        public Builder symbol(String v)                { this.symbol = v;               return this; }
        public Builder side(char v)                    { this.side = v;                 return this; }
        public Builder quantity(long v)                { this.quantity = v;             return this; }
        public Builder price(BigDecimal v)             { this.price = v;                return this; }
        public Builder priceType(int v)                { this.priceType = v;            return this; }
        public Builder partyRole(int v)                { this.partyRole = v;            return this; }
        public Builder clearingInstruction(int v)      { this.clearingInstruction = v;  return this; }
        public Builder trdSubType(char v)              { this.trdSubType = v;           return this; }
        public Builder asOfIndicator(char v)           { this.asOfIndicator = v;        return this; }
        public Builder overrideFlag(char v)            { this.overrideFlag = v;         return this; }
        public Builder transactTime(LocalDateTime v)   { this.transactTime = v;         return this; }
        public Builder symbolSfx(String v)             { this.symbolSfx = v;            return this; }
        public Builder tradeDate(String v)             { this.tradeDate = v;            return this; }
        public Builder contraBroker(String v)          { this.contraBroker = v;         return this; }
        public Builder clearingAccount(String v)       { this.clearingAccount = v;      return this; }
        public Builder tradeCondition(String v)        { this.tradeCondition = v;       return this; }
        public Builder execId(String v)                { this.execId = v;               return this; }
        public Builder orderId(String v)               { this.orderId = v;              return this; }
        public Builder publishTrdIndicator(char v)     { this.publishTrdIndicator = v;  return this; }
        public Builder shortSaleIndicator(String v)    { this.shortSaleIndicator = v;   return this; }
        public Builder orderCapacity(char v)           { this.orderCapacity = v;        return this; }
        public Builder memo(String v)                  { this.memo = v;                 return this; }
        public Builder relatedMarketCenter(String v)   { this.relatedMarketCenter = v;  return this; }
        public Builder contraClearingAcct(String v)    { this.contraClearingAcct = v;   return this; }
        public Builder contraTradePA(String v)         { this.contraTradePA = v;        return this; }

        public TradeReportEntry build() {
            if (tradeReportId == null || tradeReportId.isBlank())
                throw new IllegalStateException("tradeReportId (tag 571) is required and must be unique per day");
            if (tradeReportId.length() > 20)
                throw new IllegalStateException("tradeReportId (tag 571) must be max 20 characters");
            if (symbol == null || symbol.isBlank())
                throw new IllegalStateException("symbol (tag 55) is required");
            if (side != '1' && side != '2' && side != '8')
                throw new IllegalStateException("side (tag 54) must be '1' (buy), '2' (sell), or '8' (cross)");
            if (quantity <= 0)
                throw new IllegalStateException("quantity (tag 14) must be positive");
            if (price == null)
                throw new IllegalStateException("price (tag 6) is required");
            if (side == '8' && (contraBroker == null || contraBroker.isBlank()))
                throw new IllegalStateException("contraBroker (tag 375) is required for cross trades (side='8')");
            if (partyRole == 17 && publishTrdIndicator != 'N')
                throw new IllegalStateException(
                        "Contra-party trades (partyRole=17) must have publishTrdIndicator='N' per spec section 2.1");
            return new TradeReportEntry(this);
        }
    }
}