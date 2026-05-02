package org.todo.im;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.todo.im.server.IMServer;

@SpringBootApplication
@EnableScheduling
public class YunxunImApplication implements CommandLineRunner {

    @Autowired
    private IMServer imServer;

    public static void main(String[] args) {
        SpringApplication.run(YunxunImApplication.class, args);
    }

    @Override
    public void run(String... args) {
        Thread imThread = new Thread(() -> {
            try {
                imServer.start();
            } catch (Exception e) {
                throw new IllegalStateException("Failed to start IM WebSocket server", e);
            }
        }, "im-websocket-server");
        imThread.setDaemon(false);
        imThread.start();
    }
}

