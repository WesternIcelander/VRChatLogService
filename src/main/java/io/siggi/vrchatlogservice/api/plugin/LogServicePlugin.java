package io.siggi.vrchatlogservice.api.plugin;

import io.siggi.vrchatlogservice.VRChatLogService;
import io.siggi.vrchatlogservice.api.LogService;

import java.io.File;

public abstract class LogServicePlugin {

    private PluginDescriptor descriptor;
    public final PluginDescriptor getPluginDescriptor() {
        if (descriptor == null) {
            descriptor = getLogService().getPluginManager().getPluginDescriptor(getClass());
        }
        return descriptor;
    }

    public final LogService getLogService() {
        return VRChatLogService.instance;
    }

    private File dataFolder;

    public File getDataFolder() {
        if (dataFolder == null) {
            dataFolder = new File(VRChatLogService.instance.getPluginDataFolder(), getPluginDescriptor().name());
            if (!dataFolder.mkdirs() && !dataFolder.isDirectory()) {
                throw new RuntimeException("Could not create data folder for " + getPluginDescriptor().name());
            }
        }
        return dataFolder;
    }

    public void onLoad() {
    }

    public void onShutdown() {
    }
}
