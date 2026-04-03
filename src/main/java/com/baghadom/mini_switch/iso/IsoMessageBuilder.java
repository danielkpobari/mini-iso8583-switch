package com.baghadom.mini_switch.iso;

import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.packager.GenericPackager;
import org.springframework.stereotype.Component;

@Component
public class IsoMessageBuilder {

    private final ISOPackager packager;

    public IsoMessageBuilder() throws ISOException {
        this.packager = new GenericPackager("iso8583.xml");
    }

    public byte[] buildResponse(ISOMsg response) throws ISOException {
        response.setPackager(packager);
        return response.pack();
    }
}
