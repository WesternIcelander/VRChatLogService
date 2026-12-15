package io.siggi.vrchatlogservice.api;

import io.siggi.http.HTTPServer;
import io.siggi.vrchatlogservice.api.plugin.PluginManager;
import io.siggi.vrchatlogservice.logfile.LogReader;

import java.io.IOException;

public interface LogService {
    PluginManager getPluginManager();

    HTTPServer getHTTPServer();

    LogReader openAllLogs() throws IOException;

    void listenForLogs(String tag, LogReceiver receiver);

    void listenForLogs(LogReceiver receiver);

    GameDetails getGameDetails();
}
