package com.baghadom.mini_switch.netty;

import io.netty.handler.codec.LengthFieldBasedFrameDecoder;

public class MliFrameDecoder extends LengthFieldBasedFrameDecoder {

    public MliFrameDecoder() {
        super(65535, 0, 2, 0, 2);
    }
}
