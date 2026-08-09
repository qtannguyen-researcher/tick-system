package vn.aion.event;

/**
 * Receives engine lifecycle events published by {@code SimulationEngineImpl}.
 *
 * <p>Implementations must be side-effect-tolerant: the engine catches any
 * {@link RuntimeException} thrown from {@link #onEvent} and logs it, then
 * continues notifying the remaining listeners. Implementations should therefore
 * not rely on exceptions to signal errors back to the engine.
 *
 * <p>Because this is a {@code @FunctionalInterface}, listeners can be supplied
 * as lambda expressions or method references.
 */
@FunctionalInterface
public interface EngineEventListener {

    /**
     * Called by the engine whenever a lifecycle event occurs.
     *
     * @param event the event that was published; never {@code null}
     */
    void onEvent(EngineEvent event);
}
