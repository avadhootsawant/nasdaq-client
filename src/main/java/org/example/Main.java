package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import quickfix.*;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * NASDAQ FIX Trade Reporting Client entry point.
 *
 * Connects to the Nasdaq FIX gateway using QuickFIX/J (FIX 4.2), logs on,
 * and sends a sample Trade Report Entry message per the Nasdaq FIX Trade Reporting
 * Programming Specification Version 2026-01.
 *
 * Prerequisites:
 *   1. Update src/main/resources/fix.cfg:
 *        - SenderCompID = your 4-char MPID
 *        - SenderSubID  = your I1I2 connector ID
 *        - SocketConnectHost / SocketConnectPort = Nasdaq FIX gateway address
 *   2. Ensure network connectivity to the Nasdaq FIX gateway.
 *      Contact Nasdaq Technical Support: 212.231.5180 / tradingservices@nasdaqomx.com
 *
 * Trade reporting is available 4:00 AM – 8:00 PM ET on trading days (spec section 3.1.1).
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        // Load QuickFIX/J session configuration from classpath
        InputStream configStream = Main.class.getResourceAsStream("/fix.cfg");
        if (configStream == null) {
            throw new IllegalStateException("fix.cfg not found on classpath — check src/main/resources/fix.cfg");
        }

        SessionSettings settings       = new SessionSettings(configStream);
        NasdaqFixApplication application = new NasdaqFixApplication();
        MessageStoreFactory storeFactory = new FileStoreFactory(settings);
        LogFactory logFactory            = new FileLogFactory(settings);
        MessageFactory messageFactory    = new DefaultMessageFactory();

        SocketInitiator initiator = new SocketInitiator(
                application, storeFactory, settings, logFactory, messageFactory);

        log.info("Starting Nasdaq FIX Trade Reporting client...");
        initiator.start();

        // Register shutdown hook for clean logout
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutting down FIX initiator...");
            initiator.stop();
        }));

        // Wait for logon acknowledgement from Nasdaq (up to 30 seconds)
        boolean loggedOn = application.awaitLogon(30, TimeUnit.SECONDS);
        if (!loggedOn) {
            log.error("Logon timed out. Verify fix.cfg credentials, host/port, and network connectivity.");
            initiator.stop();
            return;
        }

        log.info("Logon successful. Sending sample trade report entry...");

        // ── Build a sample Trade Entry ────────────────────────────────────────
        // Replace these values with actual trade data for your firm.
        //
        // TradeReportID (tag 571) must be unique per day per connector for your firm.
        // A simple approach: combine a fixed prefix with timestamp millis.
        String tradeReportId = generateTradeReportId();

        TradeReportEntry entry = new TradeReportEntry.Builder()
                // Required — identification
                .tradeReportId(tradeReportId)

                // Required — trade details
                .symbol("AAPL")
                .side('1')                          // '1'=buy
                .quantity(100)
                .price(new BigDecimal("185.50"))
                .priceType(98)                      // 98=decimal unit price

                // Required — party & clearing
                .partyRole(7)                       // 7=executing firm
                .clearingInstruction(0)             // 0=FINRA clear
                .trdSubType('0')                    // '0'=no trade-through exemption

                // Required — reporting indicators
                .asOfIndicator('N')                 // 'N'=T-day (same-day trade)
                .overrideFlag('N')
                .publishTrdIndicator('Y')           // 'Y'=report to consolidated tape

                // Optional — trade metadata
                .transactTime(LocalDateTime.now(ZoneOffset.UTC))
                .tradeDate(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")))
                .tradeCondition("0")                // "0"=regular (T+1 settlement effective 5/28/24)
                .contraBroker("ABCD")               // contra party MPID — replace with real value
                .orderCapacity('P')                 // 'P'=principal

                .build();

        TradeReportSender.sendEntry(entry, application.getSessionId());

        // ── Wait for Nasdaq acknowledgement ──────────────────────────────────
        // Nasdaq will respond with a TYEN (Trade Entry Notification) containing:
        //   tag 880 (TrdMatchID) = ACT Control Number — store this for any follow-up messages
        //   tag 58  (Text)       = "TYEN" (executing party) or "CYEN" (clearing firm)
        // Handled in NasdaqFixApplication.fromApp()
        log.info("Waiting for TYEN acknowledgement from Nasdaq. Press Ctrl+C to exit.");
        Thread.currentThread().join(); // block until shutdown hook fires
    }

    /**
     * Generates a unique TradeReportID (tag 571) for the current day.
     * Must be unique per day per connector for your firm across all messages.
     * Max 20 alphanumeric characters.
     */
    private static String generateTradeReportId() {
        // Use epoch millis for uniqueness; prefix with "TR" to make it readable
        String id = "TR" + System.currentTimeMillis();
        return id.substring(0, Math.min(id.length(), 20));
    }
}
