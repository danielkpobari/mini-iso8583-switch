# mini-switch

A lightweight ISO 8583 financial switch built with Spring Boot, Netty, jPOS, and PostgreSQL. It listens for TCP connections, parses ISO 8583 messages, processes transactions, and returns ISO 8583 responses.

---

## Table of Contents

- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [ISO 8583 Message Format](#iso-8583-message-format)
- [Supported MTIs](#supported-mtis)
- [MLI (Message Length Indicator)](#mli-message-length-indicator)
- [Transaction Logic](#transaction-logic)
- [Database](#database)
- [Testing with Postman](#testing-with-postman)
- [Retry Logic](#retry-logic)
- [Logging](#logging)

---

## Architecture

```
POS Client / Postman (TCP Raw)
        │
        ▼
  [2-byte MLI prefix]
        │
        ▼
   Netty TCP Server (port 5000)
        │
        ├── MliFrameDecoder     → strips 2-byte length prefix
        ├── MliEncoder          → prepends 2-byte length to response
        ├── ReadTimeoutHandler  → closes idle connections (default 30s)
        └── IsoMessageHandler   → entry point
                │
                ├── IsoMessageParser   → raw bytes → ISOMsg
                ├── IsoLogger          → logs HEX + fields
                │
                ├── MTI 0200 → TransactionService → DB save → ISOMsg 0210
                ├── MTI 0400 → ReversalService    → DB update (reversed=true) → ISOMsg 0410
                └── MTI 0800 → Echo back 0810 (heartbeat)
```

---

## Project Structure

```
mini-switch/
├── config/
│   └── NettyConfig.java          # Binds netty.* properties
├── netty/
│   ├── NettyServer.java          # Bootstraps Netty TCP server
│   ├── IsoMessageHandler.java    # Routes messages by MTI
│   ├── MliFrameDecoder.java      # Decodes 2-byte length-prefixed frames
│   ├── MliEncoder.java           # Encodes outbound with 2-byte length prefix
│   └── IsoLogger.java            # Logs raw HEX + ISO fields
├── iso/
│   ├── IsoMessageParser.java     # Unpacks bytes → ISOMsg
│   ├── IsoMessageBuilder.java    # Builds response bytes from ISOMsg
│   └── IsoFieldExtractor.java    # Clean field accessors (PAN, amount, STAN)
├── service/
│   ├── TransactionService.java   # Authorization logic + DB save
│   └── ReversalService.java      # Reversal logic + DB update
├── domain/
│   └── Transaction.java          # JPA entity
├── repository/
│   └── TransactionRepository.java
├── resources/
│   ├── application.properties
│   └── iso8583.xml               # jPOS packager field definitions
└── MiniSwitchApplication.java
```

---

## Tech Stack

| Dependency      | Purpose                          |
|-----------------|----------------------------------|
| Spring Boot     | Application framework            |
| Netty           | Async TCP server                 |
| jPOS            | ISO 8583 parsing and packaging   |
| Spring Data JPA | Database ORM                     |
| PostgreSQL      | Persistent transaction storage   |
| Spring Retry    | Automatic retry on failures      |
| Lombok          | Boilerplate reduction            |

---

## Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL running locally (or via Docker)

Create the database before starting:

```sql
CREATE DATABASE miniswitch;
```

---

## Configuration

All config lives in `src/main/resources/application.properties`:

```properties
# PostgreSQL
spring.datasource.url=jdbc:postgresql://localhost:5432/miniswitch
spring.datasource.username=your_username
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update

# Netty TCP Server
netty.port=5000
netty.timeout-seconds=30
```

| Property                  | Default | Description                              |
|---------------------------|---------|------------------------------------------|
| `netty.port`              | 5000    | TCP port the switch listens on           |
| `netty.timeout-seconds`   | 30      | Seconds before idle connection is closed |
| `spring.jpa.hibernate.ddl-auto` | update | Auto-creates/updates DB schema     |

---

## Running the Application

```bash
mvn spring-boot:run
```

Or build and run the JAR:

```bash
mvn clean package
java -jar target/mini-switch-0.0.1-SNAPSHOT.jar
```

On startup you will see:

```
Netty TCP server started on port 5000
```

---

## ISO 8583 Message Format

The switch uses the following fields defined in `iso8583.xml`:

| Field | Name            | Type        | Length | Example          |
|-------|-----------------|-------------|--------|------------------|
| 0     | MTI             | IFA_NUMERIC | 4      | `0200`           |
| 2     | PAN             | IFA_LLNUM   | 1–19   | `4111111111111111` |
| 3     | Processing Code | IFA_NUMERIC | 6      | `000000`         |
| 4     | Amount          | IFA_NUMERIC | 12     | `000000005000`   |
| 11    | STAN            | IFA_NUMERIC | 6      | `000001`         |
| 39    | Response Code   | IFA_NUMERIC | 2      | `00`             |

**Field 2 (PAN)** uses `IFA_LLNUM` — the first 2 digits are the length of the PAN value.  
**Field 4 (Amount)** is in the smallest currency unit (e.g. kobo/cents), zero-padded to 12 digits.

---

## Supported MTIs

| Request MTI | Description          | Response MTI | Notes                              |
|-------------|----------------------|--------------|------------------------------------|
| `0200`      | Authorization        | `0210`       | Approves if amount < 100,000       |
| `0400`      | Reversal             | `0410`       | Marks original transaction reversed|
| `0800`      | Network Management   | `0810`       | Heartbeat / echo, no DB write      |

---

## MLI (Message Length Indicator)

Every message sent to and received from the switch must be prefixed with a **2-byte big-endian length** indicating the number of bytes in the ISO message body (not including the MLI itself).

```
┌──────────────┬─────────────────────────┐
│  2 bytes MLI │  N bytes ISO 8583 body  │
└──────────────┴─────────────────────────┘
```

Example: if your ISO message body is 30 bytes, prefix it with `00 1E`.

---

## Transaction Logic

**Authorization (0200):**
- Amount < `100000` → Response Code `00` (Approved)
- Amount >= `100000` → Response Code `51` (Insufficient Funds)

**Reversal (0400):**
- Looks up the original transaction by STAN (Field 11)
- Sets `reversed = true` on the record
- Always returns Response Code `00`

**Heartbeat (0800):**
- No DB interaction
- Echoes back `0810` with Response Code `00`

---

## Database

The `transaction` table is auto-created by Hibernate:

| Column        | Type    | Description                        |
|---------------|---------|------------------------------------|
| id            | BIGINT  | Auto-generated primary key         |
| pan           | VARCHAR | Card number (Field 2)              |
| amount        | VARCHAR | Transaction amount (Field 4)       |
| stan          | VARCHAR | System trace audit number (Field 11)|
| response_code | VARCHAR | `00` = approved, `51` = declined   |
| reversed      | BOOLEAN | `true` if a 0400 reversal was received |

---

## Testing with Postman

Postman supports raw TCP via its **Raw Request** feature. Since ISO 8583 is a binary TCP protocol, you need to send a raw binary payload with the 2-byte MLI prefix.

### Setup

1. Open Postman
2. Click **New** → **Raw Request**
3. Set the connection to:
   - **Host:** `localhost`
   - **Port:** `5000`
4. Set **Message type** to `Binary`

---

### Test 1 — Authorization Request (0200) — Approved

This simulates a card payment of amount `000000005000` (5000 units → below 100,000 threshold → approved).

**ISO Fields being sent:**

| Field | Value              |
|-------|--------------------|
| MTI   | `0200`             |
| 2     | `4111111111111111` |
| 3     | `000000`           |
| 4     | `000000005000`     |
| 11    | `000001`           |

**Steps in Postman:**
1. Use a hex-to-binary tool or script to build the message (see below)
2. Prepend the 2-byte MLI
3. Send as binary body

**Expected Response Fields:**

| Field | Value  |
|-------|--------|
| MTI   | `0210` |
| 39    | `00`   |

---

### Test 2 — Authorization Request (0200) — Declined

Amount `000000200000` (200,000 units → above 100,000 threshold → declined).

**ISO Fields being sent:**

| Field | Value              |
|-------|--------------------|
| MTI   | `0200`             |
| 2     | `4111111111111111` |
| 3     | `000000`           |
| 4     | `000000200000`     |
| 11    | `000002`           |

**Expected Response Fields:**

| Field | Value  |
|-------|--------|
| MTI   | `0210` |
| 39    | `51`   |

---

### Test 3 — Heartbeat (0800)

**ISO Fields being sent:**

| Field | Value  |
|-------|--------|
| MTI   | `0800` |
| 11    | `000003` |

**Expected Response Fields:**

| Field | Value  |
|-------|--------|
| MTI   | `0810` |
| 39    | `00`   |

---

### Test 4 — Reversal (0400)

Reverses the transaction with STAN `000001` (sent in Test 1).

**ISO Fields being sent:**

| Field | Value              |
|-------|--------------------|
| MTI   | `0400`             |
| 2     | `4111111111111111` |
| 3     | `000000`           |
| 4     | `000000005000`     |
| 11    | `000001`           |

**Expected Response Fields:**

| Field | Value  |
|-------|--------|
| MTI   | `0410` |
| 39    | `00`   |

After this, the transaction with STAN `000001` in the DB will have `reversed = true`.

---

### Building the Binary Payload (Helper Script)

Since Postman raw TCP requires binary, use this Java snippet to generate the hex payload you can convert:

```java
import org.jpos.iso.ISOMsg;
import org.jpos.iso.packager.GenericPackager;
import org.bouncycastle.util.encoders.Hex;

GenericPackager packager = new GenericPackager("iso8583.xml");

ISOMsg msg = new ISOMsg();
msg.setPackager(packager);
msg.setMTI("0200");
msg.set(2, "4111111111111111");
msg.set(3, "000000");
msg.set(4, "000000005000");
msg.set(11, "000001");

byte[] body = msg.pack();

// Prepend 2-byte MLI
byte[] mli = { (byte)(body.length >> 8), (byte)(body.length & 0xFF) };
byte[] full = new byte[2 + body.length];
System.arraycopy(mli, 0, full, 0, 2);
System.arraycopy(body, 0, full, 2, body.length);

System.out.println(Hex.toHexString(full)); // paste this HEX into Postman
```

Paste the printed HEX string into Postman's binary/hex input field.

---

### Alternative: Test with Netcat (nc)

```bash
# Send hex bytes directly over TCP (Linux/macOS)
echo -n "<hex_payload>" | xxd -r -p | nc localhost 5000 | xxd
```

---

## Retry Logic

`TransactionService.process()` is annotated with `@Retryable`:

- **Max attempts:** 3
- **Backoff delay:** 500ms between attempts
- **Triggers on:** any `Exception` (e.g. DB connection failure)

If all 3 attempts fail, the exception propagates and the client receives no response (connection will be closed by the timeout handler).

---

## Logging

Every inbound and outbound message is logged at `INFO` level:

```
>>> RAW HEX: 02004111111111111111000000000000050000001
>>> Field[0]: 0200
>>> Field[2]: 4111111111111111
>>> Field[4]: 000000005000
>>> Field[11]: 000001

<<< RAW HEX: 02104111111111111111000000000000050000000
<<< Field[0]: 0210
<<< Field[2]: 4111111111111111
<<< Field[39]: 00
```

To adjust log verbosity, add to `application.properties`:

```properties
logging.level.com.baghadom.mini_switch=DEBUG
```
#   m i n i - i s o 8 5 8 3 - s w i t c h  
 