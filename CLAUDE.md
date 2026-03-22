# nasdaq-client

NASDAQ FIX Trade Reporting client using QuickFIX/J (FIX 4.2).
Implements the **NASDAQ FIX Trade Reporting Programming Specification Version 2026-01**.

## Project Structure

```
src/main/java/org/example/
  Main.java                  — entry point; starts FIX engine, sends sample trade
  NasdaqFixApplication.java  — QuickFIX/J Application; handles logon/notifications
  TradeReportEntry.java      — immutable trade data value object (Builder pattern)
  TradeReportSender.java     — builds and sends FIX messages (Entry/Accept/Cancel/Break/Decline)
src/main/resources/
  fix.cfg                    — QuickFIX/J session configuration (update credentials before use)
```

## Key Spec Facts

- **FIX version**: 4.2
- **All application messages**: MsgType=8 (ExecutionReport)
- **Tag 856** (TradeReportType): 0=submit, 2=accept, 6=cancel, 7=break, 3=decline, 8=error
- **TargetCompID**: NSDQ | **TargetSubID**: T
- **SenderCompID**: your 4-char MPID | **SenderSubID**: your I1I2
- Trade reporting hours: 4:00 AM – 8:00 PM ET on trading days

## Configuration (before running)

Edit `src/main/resources/fix.cfg`:
- `SenderCompID` — your Nasdaq-assigned MPID
- `SenderSubID`  — your Nasdaq-assigned I1I2
- `SocketConnectHost` / `SocketConnectPort` — Nasdaq FIX gateway address

## Build & Run

```bash
mvn compile
mvn exec:java -Dexec.mainClass="org.example.Main"
```

## Java & Dependencies

- Java 17 (LTS)
- QuickFIX/J 3.0.0 (`quickfixj-core`, `quickfixj-messages-fix42`)
- SLF4J Simple 2.0.16