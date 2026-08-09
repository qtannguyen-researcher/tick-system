package vn.aion.logging;

/**
 * A thin logging wrapper over {@link System.Logger} that provides consistent,
 * controllable logging for engine internals without any external dependencies.
 *
 * <p>Instances are constructed with a logger name and a {@code verbose} flag.
 * When {@code verbose} is {@code false}, calls to {@link #debug(String)} are
 * silently suppressed. All other log levels ({@code info}, {@code warn},
 * {@code error}) are always forwarded to the underlying {@link System.Logger}.
 *
 * <p>No imports outside {@code java.*} are used.
 */
public final class SimulationLogger {

    private final System.Logger logger;
    private final boolean verbose;

    /**
     * Constructs a {@code SimulationLogger} using the given name as the
     * underlying {@link System.Logger} name.
     *
     * @param name    the name passed to {@link System#getLogger(String)};
     *                typically the fully-qualified class name of the caller
     * @param verbose when {@code true}, {@link #debug(String)} messages are
     *                forwarded to the logger; when {@code false} they are suppressed
     */
    public SimulationLogger(String name, boolean verbose) {
        this.logger = System.getLogger(name);
        this.verbose = verbose;
    }

    /**
     * Logs a message at {@link System.Logger.Level#INFO}.
     *
     * @param message the message to log
     */
    public void info(String message) {
        logger.log(System.Logger.Level.INFO, message);
    }

    /**
     * Logs a message at {@link System.Logger.Level#DEBUG} only when this logger
     * was constructed with {@code verbose = true}. When {@code verbose} is
     * {@code false} this method is a no-op.
     *
     * @param message the message to log
     */
    public void debug(String message) {
        if (verbose) {
            logger.log(System.Logger.Level.DEBUG, message);
        }
    }

    /**
     * Logs a message at {@link System.Logger.Level#WARNING}.
     *
     * @param message the message to log
     */
    public void warn(String message) {
        logger.log(System.Logger.Level.WARNING, message);
    }

    /**
     * Logs a message and associated throwable at {@link System.Logger.Level#ERROR}.
     *
     * @param message the message to log
     * @param t       the throwable to attach to the log record
     */
    public void error(String message, Throwable t) {
        logger.log(System.Logger.Level.ERROR, message, t);
    }
}
