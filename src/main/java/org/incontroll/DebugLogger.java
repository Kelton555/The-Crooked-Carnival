package org.incontroll;

import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Maybe a logging library is more principled, but i think our needs are simple enough for this
 * DebugLogger
 */
public class DebugLogger {
    private static final List<LogMessage> log = new LinkedList<>();
    public static boolean enabled = true;

    public static enum LogLevel {
        INFO,
        WARN,
        ERROR
    }

    private static class LogMessage {
        public LogLevel level;
        public String message;

        public LogMessage(LogLevel lvl, String msg) {
            level = lvl;
            message = msg;
        }

        @Override 
        public String toString() {
            return String.format("[%s] %s", level.name(), message);
        }
    }

    // log at a specified level
    public static void log(LogLevel level, String msg) {
        if (!enabled) {return;}
        if (level != null) {
            log.add(new LogMessage(level, msg));
        }
    }

    // log at an info level
    public static void info(String msg) {
        if (!enabled) {return;}
        log.add(new LogMessage(LogLevel.INFO, msg));
    }

    // log at a warning level
    public static void warn(String msg) {
        if (!enabled) {return;}
        log.add(new LogMessage(LogLevel.WARN, msg));
    }

    // log at an error level
    public static void error(String msg) {
        if (!enabled) {return;}
        log.add(new LogMessage(LogLevel.ERROR, msg));
    }

    // get all log messages with the provided levels
    public static List<String> getLog(Collection<LogLevel> levels) {
        return log.stream()
            .filter(msg -> {return levels.contains(msg.level);})
            .map(msg -> {return msg.toString();})
            .collect(Collectors.toList());
    }

    // get all log messages at the provided level
    public static List<String> getLog(LogLevel level) {
        return log.stream()
            .filter(msg -> {return msg.level.equals(level);})
            .map(msg -> {return msg.toString();})
            .collect(Collectors.toList());
    }

    // get all log messages at any level
    public static List<String> getLog() {
        return log.stream()
            .map(msg -> {return msg.toString();})
            .collect(Collectors.toList());
    }
}
