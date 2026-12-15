package io.siggi.vrchatlogservice;

import io.siggi.http.HTTPServer;
import io.siggi.tools.io.ConcatenatedInputStream;
import io.siggi.tools.iterator.FileIterator;
import io.siggi.tools.iterator.PathIteratorBuilder;
import io.siggi.tools.iterator.SimpleIterator;
import io.siggi.vrchatlogservice.api.GameDetails;
import io.siggi.vrchatlogservice.api.GameDetailsImpl;
import io.siggi.vrchatlogservice.api.LogReceiver;
import io.siggi.vrchatlogservice.api.LogService;
import io.siggi.vrchatlogservice.api.plugin.PluginManager;
import io.siggi.vrchatlogservice.api.plugin.PluginManagerImpl;
import io.siggi.vrchatlogservice.logfile.LogLine;
import io.siggi.vrchatlogservice.logfile.LogReader;
import io.siggi.vrchatlogservice.tools.LogCompactor;
import io.siggi.vrchatlogservice.tools.LogCopier;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public class VRChatLogService implements LogService {

    public static VRChatLogService instance;

    private final HTTPServer server;
    private final File dataDirectory;
    private final File pluginDirectory;
    private final File pluginDataDirectory;
    private final File savedLogDirectory;
    private final File watchedDirectory;
    private final LogCopier logCopier;
    private final LogCompactor logCompactor;
    private final PluginManagerImpl pluginManager;

    private final Map<String,List<LogReceiver>> logReceivers = new HashMap<>();

    private GameDetailsImpl gameDetails;

    private boolean started = false;
    private boolean stopped = false;
    private Thread watcherThread = null;

    public VRChatLogService(HTTPServer server, File dataDirectory, File pluginDirectory, File watchedDirectory) {
        this.server = server;
        this.dataDirectory = dataDirectory;
        this.pluginDirectory = pluginDirectory;
        this.pluginDataDirectory = new File(dataDirectory, "plugins");
        this.savedLogDirectory = new File(dataDirectory, "logs");
        this.watchedDirectory = watchedDirectory;
        dataDirectory.mkdirs();
        savedLogDirectory.mkdirs();
        this.logCopier = new LogCopier(watchedDirectory, savedLogDirectory, this::readLog);
        this.logCompactor = new LogCompactor(savedLogDirectory);
        this.gameDetails = new GameDetailsImpl(this);
        this.pluginManager = new PluginManagerImpl(pluginDirectory);
        instance = this;
    }

    public void start() {
        if (started) throw new IllegalStateException();
        started = true;
        pluginManager.loadPlugins();
        (watcherThread = new Thread(this::watch)).start();
    }

    public void stop() {
        if (!started || stopped) throw new IllegalStateException();
        stopped = true;
        if (watcherThread != null) {
            watcherThread.interrupt();
            try {
                watcherThread.join();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private List<File> getAllLogs() {
        List<File> logs = new ArrayList<>();
        try (FileIterator iterator = new PathIteratorBuilder(savedLogDirectory).includeFiles(true).includeDirectories(false).traverseDirectories(false).fileIterator()) {
            for (File file : iterator) {
                String name = file.getName();
                if (name.startsWith("output_log_")) {
                    logs.add(file);
                }
            }
        } catch (Exception ignored) {
        }
        logs.sort(Comparator.comparing(File::getName));
        return logs;
    }

    @Override
    public PluginManager getPluginManager() {
        return pluginManager;
    }

    @Override
    public HTTPServer getHTTPServer() {
        return server;
    }

    @Override
    public LogReader openAllLogs() throws IOException {
        SimpleIterator<InputStream> streamIterator = new SimpleIterator<>() {
            Iterator<File> allLogs = getAllLogs().iterator();
            @Override
            protected InputStream findNext() throws EndOfList {
                if (!allLogs.hasNext()) throw END;
                File next = allLogs.next();
                boolean gzip = next.getName().endsWith(".gz");
                try {
                    InputStream in = new FileInputStream(next);
                    if (gzip) {
                        in = new GZIPInputStream(in);
                    }
                    return in;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        };
        return new LogReader(new BufferedReader(new InputStreamReader(new ConcatenatedInputStream(streamIterator))));
    }

    @Override
    public void listenForLogs(String tag, LogReceiver receiver) {
        logReceivers.computeIfAbsent(tag, (t) -> new ArrayList<>()).add(receiver);
    }

    @Override
    public void listenForLogs(LogReceiver receiver) {
        listenForLogs(null, receiver);
    }

    @Override
    public GameDetails getGameDetails() {
        return gameDetails;
    }

    private void watch() {
        long lastRun = 0L;
        while (!stopped) {
            if (logCopier.run()) {
                lastRun = System.currentTimeMillis();
            }
            logCompactor.run();
            long now = System.currentTimeMillis();
            long timeSince = now - lastRun;
            long waitingTime = 500L;
            if (Math.abs(timeSince) >= 180000L) waitingTime = 60000L;
            try {
                Thread.sleep(waitingTime);
            } catch (InterruptedException e) {
            }
        }
    }

    private void readLog(LogReader logReader) {
        LogLine line;
        while ((line = logReader.read()) != null) {
            lineReceived(line);
        }
    }

    private void lineReceived(LogLine line) {
        String contents = line.lineContents();
        String tag = null;
        if (contents.indexOf("[") == 0 && contents.indexOf("]") > 0) {
            tag = Util.stripHtml(contents.substring(1, contents.indexOf("]")));
        }
        if (tag != null) {
            send(tag, line, logReceivers.get(tag));
        }
        send(tag, line, logReceivers.get(null));
    }

    private void send(String tag, LogLine line, List<LogReceiver> receivers) {
        if (receivers == null) return;
        for (LogReceiver receiver : receivers) {
            try {
                receiver.lineReceived(tag, line);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public File getPluginDataFolder() {
        return pluginDataDirectory;
    }
}
