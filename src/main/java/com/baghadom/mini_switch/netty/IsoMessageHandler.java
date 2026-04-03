package com.baghadom.mini_switch.netty;

import com.baghadom.mini_switch.iso.IsoMessageBuilder;
import com.baghadom.mini_switch.iso.IsoMessageParser;
import com.baghadom.mini_switch.service.ReversalService;
import com.baghadom.mini_switch.service.TransactionService;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import lombok.RequiredArgsConstructor;
import org.jpos.iso.ISOMsg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ChannelHandler.Sharable
public class IsoMessageHandler extends ChannelInboundHandlerAdapter {

    private static final Logger log = LoggerFactory.getLogger(IsoMessageHandler.class);

    private final IsoMessageParser parser;
    private final TransactionService transactionService;
    private final ReversalService reversalService;
    private final IsoMessageBuilder builder;
    private final IsoLogger isoLogger;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ByteBuf buffer = (ByteBuf) msg;
        byte[] bytes = new byte[buffer.readableBytes()];
        buffer.readBytes(bytes);

        ISOMsg isoRequest = parser.unpack(bytes);
        isoLogger.logIncoming(bytes, isoRequest);

        String mti = isoRequest.getMTI();
        ISOMsg isoResponse = switch (mti) {
            case "0800" -> buildEcho(isoRequest, "0810");
            case "0400" -> reversalService.process(isoRequest);
            default    -> transactionService.process(isoRequest);
        };

        byte[] responseBytes = builder.buildResponse(isoResponse);
        isoLogger.logOutgoing(responseBytes, isoResponse);
        ctx.writeAndFlush(Unpooled.wrappedBuffer(responseBytes));
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Channel error: {}", cause.getMessage());
        ctx.close();
    }

    private ISOMsg buildEcho(ISOMsg request, String responseMti) throws Exception {
        ISOMsg response = (ISOMsg) request.clone();
        response.setMTI(responseMti);
        response.set(39, "00");
        return response;
    }
}
