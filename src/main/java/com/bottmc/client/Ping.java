package com.bottmc.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;

// times a connection to the server, because proxy servers often report 1 ms in the player list
public final class Ping {
    private static volatile String value = "?";
    private static volatile boolean busy;
    private static long last;
    private static String host = "";

    public static String get() {
        Minecraft c = Minecraft.getInstance();
        var server = c.getCurrentServer();
        if (server == null) return "0";
        long now = System.currentTimeMillis();
        if (!server.ip.equals(host)) { host = server.ip; value = "?"; last = 0; }
        if (!busy && now - last > 5000) {
            busy = true;
            last = now;
            String ip = server.ip;
            Thread t = new Thread(() -> {
                try (var socket = new java.net.Socket()) {
                    var address = ServerNameResolver.DEFAULT.resolveAddress(ServerAddress.parseString(ip)).get().asInetSocketAddress();
                    long start = System.nanoTime();
                    socket.connect(address, 3000);
                    value = String.valueOf((System.nanoTime() - start) / 1_000_000);
                } catch (Exception e) {
                    value = "?";
                } finally {
                    busy = false;
                }
            }, "bott-ping");
            t.setDaemon(true);
            t.start();
        }
        return value;
    }
}
