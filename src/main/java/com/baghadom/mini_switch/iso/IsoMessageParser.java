package com.baghadom.mini_switch.iso;

import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.packager.GenericPackager;
import org.springframework.stereotype.Component;

@Component
public class IsoMessageParser {

    private final ISOPackager packager;

    public IsoMessageParser() throws ISOException {
        this.packager = new GenericPackager("iso8583.xml");
    }

    public ISOMsg unpack(byte[] messageBytes) throws ISOException {
        ISOMsg isoMsg = new ISOMsg();
        isoMsg.setPackager(packager);
        isoMsg.unpack(messageBytes);
        return isoMsg;
    }
}
