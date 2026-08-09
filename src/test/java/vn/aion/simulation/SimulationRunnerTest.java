package vn.aion.simulation;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SimulationRunner}.
 *
 * <p>Validates Requirements 8.2, 8.3, and 8.6:
 * <ul>
 *   <li>8.2 — {@code run()} calls {@code initialize()} then {@code start()} in order.</li>
 *   <li>8.3 — {@code run()} calls {@code stop()} then {@code shutdown()} after the tick loop exits.</li>
 *   <li>8.6 — On failure in {@code initialize()} or {@code start()}, cleanup ({@code stop} and
 *             {@code shutdown}) is still performed and the exception is rethrown as
 *             {@link RuntimeException}.</li>
 * </ul>
 *
 * <p>Uses hand-written {@link SimulationEngine} stubs — no mocking framework required.
 */
class SimulationRunnerTest {

    // -------------------------------------------------------------------------
    // Stub helpers
    // -------------------------------------------------------------------------

    /** Records each method call by name so tests can assert ordering. */
    private static class RecordingEngine implements SimulationEngine {
        final List<String> calls = new ArrayList<>();

        @Override public void initialize() { calls.add("initialize"); }
        @Override public void start()      { calls.add("start"); }
        @Override public void stop()       { calls.add("stop"); }
        @Override public void shutdown()   { calls.add("shutdown"); }
        @Override public void pause()      { calls.add("pause"); }
        @Override public void resume()     { calls.add("resume"); }
    }

    /** Throws on {@code initialize()} to simulate a startup failure. */
    private static class FailingInitEngine extends RecordingEngine {
        @Override
        public void initialize() {
            calls.add("initialize");
            throw new RuntimeException("initialize failed");
        }
    }

    // -------------------------------------------------------------------------
    // Normal path — Requirements 8.2 and 8.3
    // -------------------------------------------------------------------------

    @Test
    void run_normalPath_callsLifecycleMethodsInOrder() {
        RecordingEngine engine = new RecordingEngine();
        SimulationRunner runner = new SimulationRunner(engine, SimulationConfig.defaults());

        runner.run();

        assertEquals(List.of("initialize", "start", "stop", "shutdown"), engine.calls);
    }

    // -------------------------------------------------------------------------
    // Failure path — Requirement 8.6
    // -------------------------------------------------------------------------

    @Test
    void run_initializeThrows_rethrowsAsRuntimeException() {
        FailingInitEngine engine = new FailingInitEngine();
        SimulationRunner runner = new SimulationRunner(engine, SimulationConfig.defaults());

        assertThrows(RuntimeException.class, runner::run);
    }

    @Test
    void run_initializeThrows_cleanupStillPerformed() {
        FailingInitEngine engine = new FailingInitEngine();
        SimulationRunner runner = new SimulationRunner(engine, SimulationConfig.defaults());

        try { runner.run(); } catch (RuntimeException ignored) {}

        assertTrue(engine.calls.contains("stop"),     "stop() must be called on failure");
        assertTrue(engine.calls.contains("shutdown"), "shutdown() must be called on failure");
    }
}
