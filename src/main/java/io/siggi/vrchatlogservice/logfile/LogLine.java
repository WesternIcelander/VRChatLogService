package io.siggi.vrchatlogservice.logfile;

public record LogLine(String timestamp, String lineType, String lineContents) {
}
