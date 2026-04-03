package com.baghadom.mini_switch.iso;

import org.jpos.iso.ISOMsg;
import org.springframework.stereotype.Component;

@Component
public class IsoFieldExtractor {

    public String getPan(ISOMsg msg) {
        return msg.getString(2);
    }

    public String getAmount(ISOMsg msg) {
        return msg.getString(4);
    }

    public String getStan(ISOMsg msg) {
        return msg.getString(11);
    }
}
