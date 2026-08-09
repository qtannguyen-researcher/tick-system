package vn.aion.logging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based and unit tests for {@link SimulationLogger}.
 *
 * <p>Uses {@link RecordingLoggerFinder} — installed via ServiceLoader —
 * to intercept calls made to the underlying {@link System.Logger} without
 * any mocking framework.
 *
 * <p><b>Validates: Requirements 5.1, 5.2, 5.4</b>
 *
 * <h2>Property 5: debug messages suppressed when verbose=false</h2>
 * <p>For any arbitrary message string, when a {@code SimulationLogger} is
 * constructed with {@code verbose=false}, a call to {@link SimulationLogger#debug}
 * must NOT result in any {@link System.Logger.Level#DEBUG} call reaching the
 * underlying {@link System.Logger}.
 */
class SimulationLoggerTest {

    // Unique logger names so tests do not share state
    private static final String LOGGER_VERBOSE    = SimulationLoggerTest.class.getName() + ".verbose";
    private static final String LOGGER_QUIET      = SimulationLoggerTest.class.getName() + ".quiet";

    private SimulationLogger verboseLogger;
    private SimulationLogger quietLogger;

    @BeforeEach
    void setUp() {
        // Construct both loggers so the RecordingLoggerFinder registers their
        // underlying System.Logger instances.
        verboseLogger = new SimulationLogger(LOGGER_VERBOSE, true);
        quietLogger   = new SimulationLogger(LOGGER_QUIET,   false);

        // Reset recorded calls before each test for isolation.
        recording(LOGGER_VERBOSE).reset();
        recording(LOGGER_QUIET).reset();
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    private RecordingLoggerFinder.RecordingLogger recording(String name) {
        RecordingLoggerFinder finder = RecordingLoggerFinder.INSTANCE;
        assertNotNull(finder,
            "RecordingLoggerFinder was not installed — check META-INF/services/java.lang.System$LoggerFinder");
        RecordingLoggerFinder.RecordingLogger logger = finder.getLogger(name);
        assertNotNull(logger, "No RecordingLogger registered under name: " + name);
        return logger;
    }

    // -------------------------------------------------------------------------
    // Property 5: debug messages suppressed when verbose=false
    // Validates: Requirement 5.4
    // -------------------------------------------------------------------------

    /**
     * **Validates: Requirements 5.4**
     *
     * <p>For any non-null message string, {@code debug()} with {@code verbose=false}
     * must produce zero calls at {@link System.Logger.Level#DEBUG} on the underlying logger.
     */
    @Test
    void property5_debug_suppressed_for_emptyString_when_verboseFalse() {
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, "");
    }

    @Test
    void property5_debug_suppressed_for_simpleMessage_when_verboseFalse() {
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, "tick started");
    }

    @Test
    void property5_debug_suppressed_for_longMessage_when_verboseFalse() {
        String longMsg = "x".repeat(10_000);
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, longMsg);
    }

    @Test
    void property5_debug_suppressed_for_specialCharacters_when_verboseFalse() {
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, "\n\t\r\0{}[]");
    }

    @Test
    void property5_debug_suppressed_for_unicodeMessage_when_verboseFalse() {
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, "日本語テスト \uD83D\uDE00");
    }

    @Test
    void property5_debug_suppressed_for_numericString_when_verboseFalse() {
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, "42");
    }

    @Test
    void property5_debug_suppressed_for_whitespaceOnly_when_verboseFalse() {
        assertDebugSuppressed(quietLogger, LOGGER_QUIET, "   ");
    }

    // -------------------------------------------------------------------------
    // Property 5 (inverse): debug forwarded when verbose=true
    // -------------------------------------------------------------------------

    @Test
    void property5_debug_forwarded_when_verboseTrue() {
        String msg = "debug detail";
        verboseLogger.debug(msg);

        List<RecordingLoggerFinder.RecordingLogger.LogCall> calls = recording(LOGGER_VERBOSE).calls();
        long debugCount = calls.stream()
            .filter(c -> c.level() == System.Logger.Level.DEBUG)
            .count();
        assertEquals(1, debugCount,
            "Expected exactly 1 DEBUG call when verbose=true, but got: " + debugCount);
    }

    @Test
    void property5_multipleDebugCalls_allSuppressed_when_verboseFalse() {
        for (int i = 0; i < 100; i++) {
            quietLogger.debug("message-" + i);
        }
        long debugCount = recording(LOGGER_QUIET).calls().stream()
            .filter(c -> c.level() == System.Logger.Level.DEBUG)
            .count();
        assertEquals(0, debugCount,
            "No DEBUG calls should reach the underlying logger when verbose=false");
    }

    // -------------------------------------------------------------------------
    // Requirements 5.1, 5.2: info, warn, error always forwarded
    // -------------------------------------------------------------------------

    /**
     * **Validates: Requirements 5.1, 5.2**
     *
     * <p>{@code info()} must always reach the underlying logger regardless of verbose.
     */
    @Test
    void info_always_forwarded_when_verboseFalse() {
        String msg = "engine initialized";
        quietLogger.info(msg);

        assertHasCall(LOGGER_QUIET, System.Logger.Level.INFO, msg);
    }

    @Test
    void info_always_forwarded_when_verboseTrue() {
        String msg = "engine initialized verbose";
        verboseLogger.info(msg);

        assertHasCall(LOGGER_VERBOSE, System.Logger.Level.INFO, msg);
    }

    /**
     * **Validates: Requirements 5.2**
     *
     * <p>{@code warn()} must always reach the underlying logger regardless of verbose.
     */
    @Test
    void warn_always_forwarded_when_verboseFalse() {
        String msg = "slow tick detected";
        quietLogger.warn(msg);

        assertHasCall(LOGGER_QUIET, System.Logger.Level.WARNING, msg);
    }

    @Test
    void warn_always_forwarded_when_verboseTrue() {
        String msg = "slow tick detected verbose";
        verboseLogger.warn(msg);

        assertHasCall(LOGGER_VERBOSE, System.Logger.Level.WARNING, msg);
    }

    /**
     * **Validates: Requirements 5.2**
     *
     * <p>{@code error()} must always reach the underlying logger regardless of verbose.
     */
    @Test
    void error_always_forwarded_when_verboseFalse() {
        RuntimeException cause = new RuntimeException("boom");
        quietLogger.error("engine failed", cause);

        assertHasCall(LOGGER_QUIET, System.Logger.Level.ERROR, "engine failed");
    }

    @Test
    void error_always_forwarded_when_verboseTrue() {
        RuntimeException cause = new RuntimeException("boom verbose");
        verboseLogger.error("engine failed verbose", cause);

        assertHasCall(LOGGER_VERBOSE, System.Logger.Level.ERROR, "engine failed verbose");
    }

    // -------------------------------------------------------------------------
    // No cross-contamination between verbose and quiet loggers
    // -------------------------------------------------------------------------

    @Test
    void debug_suppression_does_not_affect_other_loggers() {
        // quiet logger should suppress debug
        quietLogger.debug("should be suppressed");
        // verbose logger should forward debug
        verboseLogger.debug("should be forwarded");

        long quietDebug = recording(LOGGER_QUIET).calls().stream()
            .filter(c -> c.level() == System.Logger.Level.DEBUG).count();
        long verboseDebug = recording(LOGGER_VERBOSE).calls().stream()
            .filter(c -> c.level() == System.Logger.Level.DEBUG).count();

        assertEquals(0, quietDebug, "quiet logger must not forward DEBUG");
        assertEquals(1, verboseDebug, "verbose logger must forward DEBUG");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void assertDebugSuppressed(SimulationLogger logger, String loggerName, String message) {
        logger.debug(message);
        long debugCount = recording(loggerName).calls().stream()
            .filter(c -> c.level() == System.Logger.Level.DEBUG)
            .count();
        assertEquals(0, debugCount,
            "DEBUG call must be suppressed when verbose=false, message was: [" + message + "]");
    }

    private void assertHasCall(String loggerName, System.Logger.Level level, String message) {
        List<RecordingLoggerFinder.RecordingLogger.LogCall> calls = recording(loggerName).calls();
        boolean found = calls.stream()
            .anyMatch(c -> c.level() == level && message.equals(c.message()));
        assertTrue(found,
            "Expected a " + level + " call with message [" + message + "] but calls were: " + calls);
    }
}
