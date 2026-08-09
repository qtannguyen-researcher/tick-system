package vn.aion.enums;

/**
 * Represents the lifecycle state of the simulation engine.
 *
 * <p>States progress in the following order:
 * <pre>
 *   NEW → INITIALIZED → RUNNING ⇄ PAUSED → STOPPED → TERMINATED
 * </pre>
 * Transitions outside this sequence are illegal and result in an
 * {@link IllegalStateException}.
 */
public enum EngineState {

    /** Initial state. The engine has been constructed but not yet initialized. */
    NEW,

    /**
     * The engine has been initialized. Internal components (tick loop, clock,
     * stop condition) are ready; modules have been initialized in registration
     * order.
     */
    INITIALIZED,

    /** The tick loop is actively executing ticks. */
    RUNNING,

    /**
     * Tick execution is suspended. The tick counter is frozen and no tick
     * callbacks are invoked until the engine is resumed.
     */
    PAUSED,

    /**
     * The tick loop has exited. The engine can no longer process ticks and is
     * awaiting a {@code shutdown()} call to release resources.
     */
    STOPPED,

    /**
     * All resources have been released and all modules have been shut down.
     * The engine cannot be restarted.
     */
    TERMINATED
}
