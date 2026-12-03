package com.stonedch.frontierstories.server;

import com.stonedch.frontierstories.bootstrap.Bootstrap;

import java.util.List;

public class ServerLauncher {
    private static final long TICK_MILLIS = 50;

    public static void main(String[] args) {
        var serverThread = Thread.currentThread();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            serverThread.interrupt();
            try {
                serverThread.join();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }, "server-shutdown"));

        try (var bootstrap = new Bootstrap(List.of())) {
            while (!serverThread.isInterrupted()) {
                bootstrap.update(TICK_MILLIS / 1000f);
                Thread.sleep(TICK_MILLIS);
            }
        } catch (InterruptedException exception) {
            serverThread.interrupt();
        }
    }
}
