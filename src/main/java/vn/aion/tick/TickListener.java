package vn.aion.tick;

/**
 * Receives callbacks at each phase of a simulation tick.
 *
 * <p>The tick loop invokes the three methods in strict order for every tick:
 * {@link #beforeTick} → {@link #onTick} → {@link #afterTick}. Implementations
 * must not modify the {@link Tick} they receive (it is a record and therefore
 * immutable).
 *
 * <p>All three methods run on the tick-loop thread. Implementations that need
 * to communicate results to another thread are responsible for their own
 * synchronization.
 */
public interface TickListener {

    /**
     * Called immediately before the main tick logic for the given tick.
     *
     * <p>Use this phase for any setup or pre-processing that must happen before
     * the tick body executes.
     *
     * @param tick the current tick, including its number and simulation time
     */
    void beforeTick(Tick tick);

    /**
     * Called during the main logic phase of the given tick.
     *
     * <p>This is the primary callback for simulation state updates. It runs
     * after {@link #beforeTick} and before {@link #afterTick}.
     *
     * @param tick the current tick, including its number and simulation time
     */
    void onTick(Tick tick);

    /**
     * Called immediately after the main tick logic for the given tick.
     *
     * <p>Use this phase for post-processing, cleanup, or metrics collection.
     * The {@code StopCondition} is evaluated after this method returns.
     *
     * @param tick the current tick, including its number and simulation time
     */
    void afterTick(Tick tick);
}
