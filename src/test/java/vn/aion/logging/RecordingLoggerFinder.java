package vn.aion.logging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A {@link System.LoggerFinder} installed via ServiceLoader that records every
 * {@link System.Logger#log} call made during tests.
 *
 * <p>Registered in {@code META-INF/services/java.lang.System$LoggerFinder}.
 * The JVM picks this up on first {@link System#getLogger(String)} call and
 * caches it for the lifetime of the JVM, so all subsequent calls route through
 * this finder.
 *
 * <p>Tests obtain a logger's recorded calls via {@link #getLogger(String)} on
 * the static {@link #INSTANCE} field, then inspect {@link RecordingLogger#calls()}.
 */
public final class RecordingLoggerFinder extends System.LoggerFinder {

    /** Singleton populated by the JVM after ServiceLoader discovery. */
    public static volatile RecordingLoggerFinder INSTANCE;

    private final ConcurrentHashMap<String, RecordingLogger> loggers =
            new ConcurrentHashMap<>();

    public RecordingLoggerFinder() {
        INSTANCE = this;
    }

    @Override
    public System.Logger getLogger(String name, Module module) {
        return loggers.computeIfAbsent(name, RecordingLogger::new);
    }

    /**
     * Returns the {@link RecordingLogger} registered under {@code name},
     * or {@code null} if no logger has been requested under that name yet.
     */
    public RecordingLogger getLogger(String name) {
        return loggers.get(name);
    }

    // -------------------------------------------------------------------------
    // Inner type: RecordingLogger
    // -------------------------------------------------------------------------

    /**
     * A {@link System.Logger} that records every {@code log(Level, …)} call
     * in an in-memory list for test assertion.
     */
    public static final class RecordingLogger implements System.Logger {

        /** A single recorded log invocation. */
        public record LogCall(Level level, String message) {}

        private final String name;
        private final List<LogCall> calls = Collections.synchronizedList(new ArrayList<>());

        RecordingLogger(String name) {
            this.name = name;
        }

        /** Returns an unmodifiable snapshot of all recorded log calls so far. */
        public List<LogCall> calls() {
            synchronized (calls) {
                return List.copyOf(calls);
            }
        }

        /** Clears the recorded call list (useful for test isolation). */
        public void reset() {
            calls.clear();
        }

        // --- System.Logger contract ------------------------------------------

        @Override
        public String getName() {
            return name;
        }

        @Override
        public boolean isLoggable(Level level) {
            return true; // accept everything so SimulationLogger's guard is what matters
        }

        @Override
        public void log(Level level, ResourceBundle bundle, String msg, Throwable thrown) {
            calls.add(new LogCall(level, msg));
        }

        @Override
        public void log(Level level, ResourceBundle bundle, String format, Object... params) {
            calls.add(new LogCall(level, format));
        }
    }
}
