package io.siggi.vrchatlogservice.api;

import io.siggi.vrchatlogservice.logfile.LogLine;

@FunctionalInterface
public interface LogReceiver {
    void lineReceived(String tag, LogLine line);
}
