package io.siggi.vrchatlogservice.api.plugin;

import io.siggi.vrchatlogservice.Util;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class PluginManagerImpl implements PluginManager {

    private boolean loaded = false;
    private final File pluginDirectory;
    private final List<File> pluginFiles = new ArrayList<>();
    private ClassLoader classLoader;
    private final Map<String, PluginDescriptor> pluginDescriptors = new HashMap<>();
    private final Map<String, LogServicePlugin> plugins = new HashMap<>();

    public PluginManagerImpl(File pluginDirectory) {
        this.pluginDirectory = pluginDirectory;
    }

    public void addPlugin(File jar) {
        if (loaded) {
            throw new IllegalStateException("Plugin manager already loaded plugins.");
        }
        pluginFiles.add(jar);
    }

    public void loadPlugins() {
        if (loaded) return;
        loaded = true;
        File[] files = pluginDirectory.listFiles();
        if (files != null)
            pluginFiles.addAll(Arrays.asList(files));
        List<URL> jars = new ArrayList<>(pluginFiles.size());
        for (File file : pluginFiles) {
            String name = file.getName();
            if (name.endsWith(".jar")) {
                PluginDescriptor descriptor = getPluginDescriptor(file);
                if (descriptor == null || descriptor.name() == null || descriptor.main() == null) continue;
                try {
                    jars.add(file.toURI().toURL());
                    pluginDescriptors.put(descriptor.main(), descriptor);
                } catch (IOException ignored) {
                }
            }
        }
        classLoader = new URLClassLoader(jars.toArray(new URL[jars.size()]));
        for (PluginDescriptor descriptor : pluginDescriptors.values()) {
            try {
                Class<?> pluginClass = classLoader.loadClass(descriptor.main());
                if (!LogServicePlugin.class.isAssignableFrom(pluginClass)) continue;
                LogServicePlugin plugin = (LogServicePlugin) pluginClass.getConstructor().newInstance();
                plugins.put(descriptor.name(), plugin);
            } catch (ClassNotFoundException | InvocationTargetException | InstantiationException |
                     IllegalAccessException | NoSuchMethodException e) {
                e.printStackTrace();
            }
        }
        for (LogServicePlugin plugin : plugins.values()) {
            try {
                plugin.onLoad();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void shutdown() {
        for (LogServicePlugin plugin : plugins.values()) {
            try {
                plugin.onShutdown();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private PluginDescriptor getPluginDescriptor(File file) {
        try (ZipFile zf = new ZipFile(file)) {
            ZipEntry entry = zf.getEntry("vrcls-plugin.json");
            if (entry == null) return null;
            InputStream in = zf.getInputStream(entry);
            return Util.gson.fromJson(new InputStreamReader(in), PluginDescriptor.class);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public LogServicePlugin getPlugin(String name) {
        return plugins.get(name);
    }

    @Override
    public PluginDescriptor getPluginDescriptor(Class<? extends LogServicePlugin> pluginMainClass) {
        return pluginDescriptors.get(pluginMainClass.getName());
    }
}
