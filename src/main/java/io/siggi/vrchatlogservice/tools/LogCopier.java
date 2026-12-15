package io.siggi.vrchatlogservice.tools;

import io.siggi.tools.io.IO;
import io.siggi.tools.iterator.FileIterator;
import io.siggi.tools.iterator.PathIteratorBuilder;
import io.siggi.vrchatlogservice.logfile.LogReader;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.function.Consumer;

public class LogCopier {
    private final File from;
    private final File to;
    private final Consumer<LogReader> logConsumer;

    public LogCopier(File from, File to, Consumer<LogReader> logConsumer) {
        this.from = from;
        this.to = to;
        this.logConsumer = logConsumer;
    }

    public boolean run() {
        boolean didCopy = false;
        try (FileIterator iterator = new PathIteratorBuilder(from).includeFiles(true).includeDirectories(false).traverseDirectories(false).fileIterator()) {
            for (File file : iterator) {
                String name = file.getName();
                if (name.startsWith("output_log_")) {
                    if (copy(file)) didCopy = true;
                }
            }
        } catch (IOException e) {
            System.err.print("Exception while iterating log files: ");
            e.printStackTrace();
        }
        return didCopy;
    }

    private boolean copy(File file) {
        try {
            File target = new File(to, file.getName());
            File targetGzipped = new File(to, file.getName() + ".gz");
            if (targetGzipped.exists()) return false;
            if (target.length() >= file.length()) {
                return false;
            }
            long offset = target.length();
            try (FileInputStream in = new FileInputStream(file)) {
                in.skipNBytes(offset);
                try (FileOutputStream out = new FileOutputStream(target, true)) {
                    IO.copy(in, out, null);
                }
            }
            if (logConsumer != null) {
                FileInputStream in = new FileInputStream(target);
                in.skipNBytes(offset);
                try (LogReader reader = new LogReader(new BufferedReader(new InputStreamReader(in)))) {
                    logConsumer.accept(reader);
                }
            }
            return true;
        } catch (IOException e) {
            System.err.print("Exception while handling " + file.getName() + ": ");
            e.printStackTrace();
        }
        return false;
    }
}
