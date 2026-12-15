package io.siggi.vrchatlogservice;

import io.siggi.http.HTTPServer;
import io.siggi.http.HTTPServerBuilder;

import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Main {

    private static ServerSocket serverSocket;
    private static HTTPServer server;
    private static VRChatLogService logServices;

    public static void main(String[] args) throws IOException {
        File dataDir = new File("data");
        File pluginDir = new File("plugins");
        File vrchatDirectory = findVrChatDirectory();
        int port = 30201;
        serverSocket = new ServerSocket(port);
        server = new HTTPServerBuilder().build();
        logServices = new VRChatLogService(server, dataDir, pluginDir, vrchatDirectory);
        logServices.start();
        new Thread(() -> {
            try {
                while (true) {
                    Socket socket = serverSocket.accept();
                    server.handle(socket);
                }
            } catch (Exception ignored) {
            }
        }).start();
        Thread shutdownHook = new Thread(Main::shutdown);
        Runtime.getRuntime().addShutdownHook(shutdownHook);
    }

    private static File findVrChatDirectory() {
        String[] directories = new String[] {
                "vrchat",
                System.getenv("LOCALAPPDATA") + "Low/VRChat/VRChat"
        };
        for (String path : directories) {
            File f = new File(path.replace("/", File.separator));
            if (f.exists()) return f;
        }
        return null;
    }

    private static void shutdown() {
        try {
            serverSocket.close();
        } catch (Exception ignored) {
        }
        try {
            logServices.stop();
        } catch (Exception ignored) {
        }
    }
}
