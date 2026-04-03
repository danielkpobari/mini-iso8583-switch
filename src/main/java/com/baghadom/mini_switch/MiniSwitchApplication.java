package com.baghadom.mini_switch;

import com.baghadom.mini_switch.netty.NettyServer;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;

@SpringBootApplication
@EnableRetry
@RequiredArgsConstructor
public class MiniSwitchApplication implements CommandLineRunner {

    private final NettyServer nettyServer;

    public static void main(String[] args) {
        SpringApplication.run(MiniSwitchApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        nettyServer.start();
    }
}
