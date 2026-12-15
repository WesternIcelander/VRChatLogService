package io.siggi.vrchatlogservice.api.plugin;

public interface PluginManager {
    LogServicePlugin getPlugin(String name);

    PluginDescriptor getPluginDescriptor(Class<? extends LogServicePlugin> pluginMainClass);
}
