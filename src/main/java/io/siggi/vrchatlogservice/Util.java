package io.siggi.vrchatlogservice;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.siggi.reflectionfreedom.ReflectionFreedom;
import io.siggi.reflectionfreedom.Signatures;
import io.siggi.tools.SimpleDateTime;

import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPOutputStream;

public class Util {
    public static final Gson gson;
    static {
        gson = new GsonBuilder().create();
    }
    private static boolean resolvedGzip = false;
    private static Field deflaterField = null;
    private static Field crcField = null;
    private static boolean setupDeflater() {
        if (!resolvedGzip) {
            try {
                Field field = ReflectionFreedom.getField(DeflaterOutputStream.class, "def", Signatures.signature(Deflater.class), false);
                ReflectionFreedom.setAccessible(field, true);
                deflaterField = field;
            } catch (Throwable ignored) {
            }
            try {
                Field field = ReflectionFreedom.getField(GZIPOutputStream.class, "def", Signatures.signature(Deflater.class), false);
                ReflectionFreedom.setAccessible(field, true);
                crcField = field;
            } catch (Throwable ignored) {
            }
            resolvedGzip = true;
        }
        return deflaterField != null && crcField != null;
    }
    public static boolean superCompact(GZIPOutputStream out) {
        if (!setupDeflater()) return false;
        try {
            CRC32 crc = (CRC32) crcField.get(out);
            if (crc.getValue() != 0L) {
                // not the most reliable way to detect if the stream has been written to
                // only one in 4 billion chance that this will fail though.
                throw new IllegalStateException("Can only change compression level on stream that has not yet been written to.");
            }
            deflaterField.set(out, new Deflater(Deflater.BEST_COMPRESSION, true));
            return true;
        } catch (Exception ignored) {
        }
        return false;
    }

    public static String stripHtml(String string) {
        int pos;
        while ((pos = string.indexOf("<")) >= 0) {
            int end = string.indexOf(">", pos);
            if (end == -1) break;
            string = string.substring(0, pos) + string.substring(end + 1);
        }
        return string;
    }

    private static final SimpleDateTime simpleDateTime = SimpleDateTime.of(
            DateTimeFormatter.ISO_INSTANT,
            ZoneId.of("UTC")
    );

    public static String time() {
        long now = System.currentTimeMillis();
        now -= (now % 1000L);
        return simpleDateTime.format(now);
    }

    public static String timeForFile() {
        return time()
                .replace("T", "_")
                .replace("Z", "")
                .replace(":", "-");
    }

    public static void write(File file, String content) throws IOException {
        write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    public static void write(File file, byte[] content) throws IOException {
        try (OutputStream out = Files.newOutputStream(file.toPath())) {
            out.write(content);
        }
    }

    public static String readString(File file) throws IOException {
        byte[] data = readData(file);
        return new String(data, StandardCharsets.UTF_8);
    }

    public static byte[] readData(File file) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = Files.newInputStream(file.toPath())) {
            in.transferTo(out);
        }
        return out.toByteArray();
    }
}
