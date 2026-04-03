package com.baghadom.mini_switch.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import com.baghadom.mini_switch.config.NettyConfig;
import io.netty.handler.timeout.ReadTimeoutHandler;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class NettyServer {

    private static final Logger log = LoggerFactory.getLogger(NettyServer.class);

    private final IsoMessageHandler isoMessageHandler;
    private final NettyConfig nettyConfig;

    public void start() throws InterruptedException {
        EventLoopGroup boss = new NioEventLoopGroup();
        EventLoopGroup worker = new NioEventLoopGroup();

        new ServerBootstrap()
            .group(boss, worker)
            .channel(NioServerSocketChannel.class)
            .childHandler(new ChannelInitializer<SocketChannel>() {
                protected void initChannel(SocketChannel ch) {
                    ch.pipeline().addLast(new MliFrameDecoder());
                    ch.pipeline().addLast(new MliEncoder());
                    ch.pipeline().addLast(new ReadTimeoutHandler(nettyConfig.getTimeoutSeconds(), TimeUnit.SECONDS));
                    ch.pipeline().addLast(isoMessageHandler);
                }
            })
            .bind(nettyConfig.getPort()).sync();

        log.info("Netty TCP server started on port {}", nettyConfig.getPort());
    }
}
