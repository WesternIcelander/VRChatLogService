package io.siggi.vrchatlogservice.tools;

import io.siggi.tools.io.IO;
import io.siggi.tools.iterator.FileIterator;
import io.siggi.tools.iterator.PathIteratorBuilder;
import io.siggi.vrchatlogservice.Util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.GZIPOutputStream;

public class LogCompactor {
    private final File directory;

    public LogCompactor(File directory) {
        this.directory = directory;
    }

    public void run() {
        long now = System.currentTimeMillis();
        try (FileIterator iterator = new PathIteratorBuilder(directory).includeDirectories(false).includeFiles(true).traverseDirectories(false).fileIterator()) {
            for (File file : iterator) {
                String name = file.getName();
                if (name.endsWith(".txt") && file.lastModified() < now - 86400000L) {
                    compact(file, new File(file.getParentFile(), name + ".gz"));
                }
            }
        } catch (Exception e) {
            System.err.print("Exception while compacting log files: ");
            e.printStackTrace();
        }
    }

    private void compact(File from, File to) throws IOException {
        try (FileInputStream in = new FileInputStream(from)) {
            try (GZIPOutputStream out = new GZIPOutputStream(new FileOutputStream(to))) {
                Util.superCompact(out);
                IO.copy(in, out, null);
            }
        }
        to.setLastModified(from.lastModified());
        from.delete();
    }

}
