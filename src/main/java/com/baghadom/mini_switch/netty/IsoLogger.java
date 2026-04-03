package com.baghadom.mini_switch.netty;

import org.jpos.iso.ISOMsg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class IsoLogger {

    private static final Logger log = LoggerFactory.getLogger(IsoLogger.class);

    public void logIncoming(byte[] raw, ISOMsg msg) {
        log.info(">>> RAW HEX: {}", bytesToHex(raw));
        logFields(">>>", msg);
    }

    public void logOutgoing(byte[] raw, ISOMsg msg) {
        log.info("<<< RAW HEX: {}", bytesToHex(raw));
        logFields("<<<", msg);
    }

    private void logFields(String dir, ISOMsg msg) {
        try {
            for (int i = 0; i <= 128; i++) {
                if (msg.hasField(i)) {
                    log.info("{} Field[{}]: {}", dir, i, msg.getString(i));
                }
            }
        } catch (Exception e) {
            log.warn("Failed to log ISO field: {}", e.getMessage());
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X", b));
        return sb.toString();
    }
}
