package vn.aion.simulation;

/**
 * Controls the lifecycle of the simulation engine.
 *
 * <p>The engine progresses through states in this order:
 * {@code NEW → INITIALIZED → RUNNING → STOPPED → TERMINATED}.
 * Pause and resume are optional transitions available while the engine is
 * {@code RUNNING}. Calling lifecycle methods out of sequence results in an
 * {@link IllegalStateException}.
 */
public interface SimulationEngine {

    /**
     * Transitions the engine from {@code NEW} to {@code INITIALIZED}.
     *
     * <p>Constructs internal components (tick loop, clock, stop condition) and
     * initializes all registered modules in registration order. Must be called
     * exactly once before {@link #start()}.
     *
     * @throws IllegalStateException if the engine is not in state {@code NEW}
     */
    void initialize();

    /**
     * Transitions the engine from {@code INITIALIZED} to {@code RUNNING} and
     * blocks until the tick loop exits.
     *
     * <p>The tick loop runs until a {@code StopCondition} triggers, {@link #stop()}
     * is called from another thread, or the thread is interrupted.
     *
     * @throws IllegalStateException if the engine is not in state {@code INITIALIZED}
     */
    void start();

    /**
     * Transitions the engine from {@code RUNNING} to {@code PAUSED}.
     *
     * <p>Tick execution is suspended at the next iteration boundary. No tick
     * callbacks are invoked and the tick counter is not advanced while paused.
     *
     * @throws IllegalStateException if the engine is not in state {@code RUNNING}
     */
    void pause();

    /**
     * Transitions the engine from {@code PAUSED} back to {@code RUNNING}.
     *
     * <p>Unblocks the tick loop; the next tick dispatched will have the number
     * immediately following the last completed tick before the pause.
     *
     * @throws IllegalStateException if the engine is not in state {@code PAUSED}
     */
    void resume();

    /**
     * Signals the tick loop to halt and transitions the engine to {@code STOPPED}.
     *
     * <p>If the engine is currently {@code PAUSED}, it is unblocked before
     * stopping so the loop thread can exit cleanly. Safe to call from any thread.
     *
     * @throws IllegalStateException if the engine is already {@code STOPPED} or
     *                               {@code TERMINATED}
     */
    void stop();

    /**
     * Transitions the engine from {@code STOPPED} to {@code TERMINATED} and
     * releases all resources.
     *
     * <p>Invokes {@code shutdown()} on all registered modules in reverse
     * registration order. Shutdown exceptions are logged and do not prevent
     * remaining modules from shutting down.
     *
     * @throws IllegalStateException if the engine is not in state {@code STOPPED}
     */
    void shutdown();
}
