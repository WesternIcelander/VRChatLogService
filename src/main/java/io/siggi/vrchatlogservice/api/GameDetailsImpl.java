package io.siggi.vrchatlogservice.api;

import io.siggi.vrchatlogservice.VRChatLogService;
import io.siggi.vrchatlogservice.logfile.LogLine;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GameDetailsImpl implements GameDetails {

    private final LogService logService;

    private static final Pattern USER_AUTHENTICATED = Pattern.compile("User Authenticated: (.*) \\((usr_[0-9a-f\\-]*)\\)");
    private String playerName;
    private String playerId;

    private static final Pattern JOINING_WORLD = Pattern.compile("Joining ((wrld_[0-9a-f\\-]*):(.*?)~.*)");
    private String world;
    private String instanceId;
    private String shortInstanceId;

    public GameDetailsImpl(VRChatLogService logService) {
        this.logService = logService;
    }

    public void setup() {
        logService.listenForLogs(this::logReceived);
    }

    private void logReceived(String tag, LogLine logLine) {
        String contents = logLine.lineContents();
        Matcher authMatcher = USER_AUTHENTICATED.matcher(contents);
        if (authMatcher.find()) {
            playerName = authMatcher.group(1);
            playerId = authMatcher.group(2);
        }
        Matcher joinMatcher = JOINING_WORLD.matcher(contents);
        if (joinMatcher.find()) {
            world = joinMatcher.group(2);
            instanceId = joinMatcher.group(1);
            shortInstanceId = joinMatcher.group(3);
        }
    }

    @Override
    public String getPlayerName() {
        return playerName;
    }

    @Override
    public String getPlayerId() {
        return playerId;
    }

    @Override
    public String getWorld() {
        return world;
    }

    @Override
    public String getInstanceId() {
        return instanceId;
    }

    @Override
    public String getShortInstanceId() {
        return shortInstanceId;
    }
}
