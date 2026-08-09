package vn.aion.simulation;

import vn.aion.enums.EngineState;
import vn.aion.event.EngineEvent;
import vn.aion.event.EngineEventListener;
import vn.aion.logging.SimulationLogger;
import vn.aion.module.Module;
import vn.aion.module.ModuleManager;
import vn.aion.tick.LoggingTickListener;
import vn.aion.tick.SimulationClock;
import vn.aion.tick.StopCondition;
import vn.aion.tick.Tick;
import vn.aion.tick.TickListener;
import vn.aion.tick.TickLoop;

import java.util.List;

/**
 * Primary implementation of {@link SimulationEngine}.
 *
 * <p>Accepts a {@link SimulationConfig} and a list of {@link EngineEventListener}s
 * at construction time. All lifecycle configuration (tick rate, max tick, verbosity)
 * is sourced from the config record; no constants are hardcoded in this class.
 *
 * <p>Engine lifecycle events ({@link EngineEvent}) are dispatched to all registered
 * listeners. Exceptions thrown by individual listeners are caught, logged, and
 * discarded so that remaining listeners always receive the event.
 *
 * <p>Module teardown is performed in {@link #shutdown()} via {@link ModuleManager#shutdownAll()},
 * which iterates modules in reverse registration order and swallows per-module exceptions.
 */
public class SimulationEngineImpl implements SimulationEngine {

    // ── Fields ──────────────────────────────────────────────────────────────

    private final SimulationConfig config;
    private final List<EngineEventListener> eventListeners;
    private final SimulationLogger logger;
    private final ModuleManager modules;

    private EngineState state = EngineState.NEW;
    private TickLoop tickLoop;

    // ── Constructor ─────────────────────────────────────────────────────────

    /**
     * Constructs a {@code SimulationEngineImpl} with the supplied configuration
     * and event listeners.
     *
     * @param config         the immutable configuration for this engine run
     * @param eventListeners the listeners to notify of lifecycle events;
     *                       a defensive copy is taken so later mutations to the
     *                       caller's list have no effect
     */
    public SimulationEngineImpl(SimulationConfig config, List<EngineEventListener> eventListeners) {
        this.config = config;
        this.eventListeners = List.copyOf(eventListeners);
        this.logger = new SimulationLogger(SimulationEngineImpl.class.getName(), config.verbose());
        this.modules = new ModuleManager(logger);
    }

    // ── SimulationEngine ─────────────────────────────────────────────────────

    @Override
    public void initialize() {
        requireState(EngineState.NEW);

        modules.initializeAll();

        SimulationClock clock = new SimulationClock(config.tickRate());

        StopCondition stop = config.maxTick() > 0
                ? StopCondition.afterTick(config.maxTick())
                : StopCondition.never();

        LoggingTickListener inner = new LoggingTickListener(logger);

        TickListener dispatchingListener = new TickListener() {
            @Override
            public void beforeTick(Tick tick) {
                dispatch(new EngineEvent.TickStarted(tick));
                inner.beforeTick(tick);
            }

            @Override
            public void onTick(Tick tick) {
                inner.onTick(tick);
            }

            @Override
            public void afterTick(Tick tick) {
                inner.afterTick(tick);
                dispatch(new EngineEvent.TickFinished(tick));
            }
        };

        tickLoop = new TickLoop(config.tickRate(), dispatchingListener, stop, clock);

        state = EngineState.INITIALIZED;
        logger.info("Engine initialized");

        dispatch(new EngineEvent.EngineInitialized());
    }

    @Override
    public void start() {
        requireState(EngineState.INITIALIZED);

        state = EngineState.RUNNING;
        logger.info("Engine started");

        dispatch(new EngineEvent.EngineStarted());

        tickLoop.start();
    }

    @Override
    public void pause() {
        requireState(EngineState.RUNNING);

        state = EngineState.PAUSED;
        tickLoop.pause();
        logger.debug("Engine paused");
    }

    @Override
    public void resume() {
        requireState(EngineState.PAUSED);

        state = EngineState.RUNNING;
        tickLoop.resume();
        logger.debug("Engine resumed");
    }

    @Override
    public void stop() {
        if (state != EngineState.RUNNING && state != EngineState.PAUSED) {
            throw new IllegalStateException(
                    "Cannot stop engine while state is " + state
            );
        }

        // stop() in TickLoop already calls notifyAll(), waking a paused loop.
        tickLoop.stop();

        state = EngineState.STOPPED;
        logger.info("Engine stopped");

        dispatch(new EngineEvent.EngineStopped());
    }

    @Override
    public void shutdown() {
        requireState(EngineState.STOPPED);

        modules.shutdownAll();

        state = EngineState.TERMINATED;
        logger.info("Engine terminated");
    }

    // ── Public extension point ───────────────────────────────────────────────

    /**
     * Registers a module for lifecycle management. Must be called before
     * {@link #initialize()} so the module participates in {@code initializeAll()}
     * and {@code shutdownAll()}.
     *
     * @param module the module to register; must not be {@code null}
     */
    public void registerModule(Module module) {
        modules.register(module);
    }

    /**
     * Returns the current engine state.
     *
     * @return the current {@link EngineState}
     */
    public EngineState getState() {
        return state;
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Dispatches {@code event} to every registered listener.
     *
     * <p>Any {@link RuntimeException} thrown by a listener is caught and logged;
     * the remaining listeners still receive the event.
     */
    private void dispatch(EngineEvent event) {
        for (EngineEventListener listener : eventListeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                logger.error("EngineEventListener threw exception", e);
            }
        }
    }

    private void requireState(EngineState expected) {
        if (state != expected) {
            throw new IllegalStateException(
                    "Expected state " + expected + " but current state is " + state
            );
        }
    }
}
