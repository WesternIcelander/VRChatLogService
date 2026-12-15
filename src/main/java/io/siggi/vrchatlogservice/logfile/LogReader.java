package io.siggi.vrchatlogservice.logfile;

import io.siggi.tools.iterator.SimpleIterator;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.util.Iterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogReader implements Closeable, Iterable<LogLine> {

    // 1(date) 2(time) 3(line type) 4(line content)
    private static final Pattern LOG_LINE_PATTERN = Pattern.compile("([0-9]{4,}\\.[0-9]{2}\\.[0-9]{2}) ([0-9]{2}:[0-9]{2}:[0-9]{2}) (.{11})-  (.*)", Pattern.DOTALL);

    private final BufferedReader reader;
    private boolean closed = false;

    private String previousLine = null;

    public LogReader(BufferedReader reader) {
        this.reader = reader;
    }

    private String readLine() throws IOException {
        if (previousLine != null) {
            String line = previousLine;
            previousLine = null;
            return line;
        }
        return reader.readLine();
    }

    public LogLine read() {
        try {
            String firstLine;
            do {
                firstLine = readLine();
                if (firstLine == null) return null;
            } while (!LOG_LINE_PATTERN.matcher(firstLine).matches());
            StringBuilder sb = new StringBuilder(firstLine);
            while (true) {
                String line = readLine();
                if (line == null || LOG_LINE_PATTERN.matcher(line).matches()) {
                    previousLine = line;
                    break;
                }
                sb.append("\n");
                sb.append(line);
            }
            LogLine line = makeLine(sb.toString());
            if (line == null) throw new RuntimeException("This should never happen :sweat_smile:");
            return line;
        } catch (IOException e) {
            return null;
        }
    }

    private LogLine makeLine(String string) {
        Matcher matcher = LOG_LINE_PATTERN.matcher(string);
        if (!matcher.matches()) return null;
        String date = matcher.group(1);
        String time = matcher.group(2);
        String lineType = matcher.group(3).trim();
        String lineContents = matcher.group(4);
        return new LogLine(date + " " + time, lineType, lineContents);
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        reader.close();
    }

    public Iterator<LogLine> iterator() {
        return new SimpleIterator<LogLine>() {
            @Override
            protected LogLine findNext() throws EndOfList {
                LogLine line = read();
                if (line == null) throw END;
                return line;
            }
        };
    }
}
