package vn.aion.event;

import vn.aion.tick.Tick;

/**
 * Sealed hierarchy of engine lifecycle events.
 *
 * <p>All permitted subtypes are defined as nested records within this interface,
 * ensuring the event hierarchy is closed to external implementations. Consumers
 * can exhaustively pattern-match over all event types without a default case.</p>
 */
public sealed interface EngineEvent
        permits EngineEvent.EngineInitialized,
                EngineEvent.EngineStarted,
                EngineEvent.TickStarted,
                EngineEvent.TickFinished,
                EngineEvent.EngineStopped {

    /**
     * Fired once after the engine completes its {@code initialize()} phase,
     * before any ticks are processed.
     */
    record EngineInitialized() implements EngineEvent {}

    /**
     * Fired once when the engine transitions to the RUNNING state and the
     * tick loop is about to begin.
     */
    record EngineStarted() implements EngineEvent {}

    /**
     * Fired at the beginning of each tick, before the tick listeners are invoked.
     *
     * @param tick the tick that is about to be processed
     */
    record TickStarted(Tick tick) implements EngineEvent {}

    /**
     * Fired at the end of each tick, after all tick listeners have been invoked.
     *
     * @param tick the tick that was just processed
     */
    record TickFinished(Tick tick) implements EngineEvent {}

    /**
     * Fired once after the engine transitions to the STOPPED state and the
     * tick loop has exited.
     */
    record EngineStopped() implements EngineEvent {}
}
