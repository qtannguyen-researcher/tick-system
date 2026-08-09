package vn.aion;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.aion.enums.EngineState;
import vn.aion.event.EngineEvent;
import vn.aion.event.EngineEventListener;
import vn.aion.simulation.SimulationConfig;
import vn.aion.simulation.SimulationEngineImpl;
import vn.aion.simulation.SimulationRunner;
import vn.aion.tick.Tick;
import vn.aion.tick.TickRate;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for the full engine lifecycle.
 *
 * <p>Exercises the complete {@code NEW → INITIALIZED → RUNNING → STOPPED → TERMINATED}
 * state sequence using a {@link SimulationRunner} with a {@link SimulationConfig} whose
 * {@code maxTick = 10}.
 *
 * <p>Validates Requirements 9.6, 9.7, and 9.8:
 * <ul>
 *   <li>9.6 — At least one unit/integration test per milestone deliverable.</li>
 *   <li>9.7 — {@code FullEngineLifecycleIT} exercises the full lifecycle with a
 *       10-tick stop condition.</li>
 *   <li>9.8 — No {@code System.out.println} output is produced during the run by
 *       classes in {@code vn.aion.simulation} or {@code vn.aion.tick}.</li>
 * </ul>
 */
class FullEngineLifecycleIT {

    /** Number of ticks the engine should run before stopping. */
    private static final long MAX_TICK = 10;

    // ── System.out capture ──────────────────────────────────────────────────

    private PrintStream originalOut;
    private ByteArrayOutputStream capturedOut;

    @BeforeEach
    void redirectStdout() {
        originalOut = System.out;
        capturedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(capturedOut));
    }

    @AfterEach
    void restoreStdout() {
        System.setOut(originalOut);
    }

    // ── Tests ────────────────────────────────────────────────────────────────

    /**
     * Runs a complete 10-tick simulation and asserts:
     * <ol>
     *   <li>Final engine state is {@link EngineState#TERMINATED}.</li>
     *   <li>The event sequence is exactly:
     *       {@code EngineInitialized, EngineStarted,
     *       10 × (TickStarted, TickFinished),
     *       EngineStopped}.</li>
     *   <li>Nothing is written to {@code System.out} during the run
     *       (Requirement 9.8).</li>
     * </ol>
     *
     * <p><b>Validates: Requirements 9.6, 9.7, 9.8</b>
     */
    @Test
    void fullLifecycle_tenTicks_stateAndEventsAndNoStdout() {
        // ── Arrange ────────────────────────────────────────────────────────
        SimulationConfig config = new SimulationConfig(
                new TickRate(200),   // fast TPS so the test completes quickly
                MAX_TICK,
                false,
                false
        );

        List<EngineEvent> receivedEvents = new ArrayList<>();
        EngineEventListener recorder = receivedEvents::add;

        SimulationEngineImpl engine = new SimulationEngineImpl(config, List.of(recorder));
        SimulationRunner runner = new SimulationRunner(engine, config);

        // ── Act ────────────────────────────────────────────────────────────
        runner.run();

        // ── Assert: final state ────────────────────────────────────────────
        assertEquals(
                EngineState.TERMINATED,
                engine.getState(),
                "Engine must be in TERMINATED state after runner.run() completes"
        );

        // ── Assert: event sequence ─────────────────────────────────────────
        List<EngineEvent> expected = buildExpectedEventSequence(MAX_TICK);

        assertEquals(
                expected.size(),
                receivedEvents.size(),
                "Event count mismatch — expected " + expected.size()
                        + " but got " + receivedEvents.size()
        );

        for (int i = 0; i < expected.size(); i++) {
            EngineEvent exp = expected.get(i);
            EngineEvent act = receivedEvents.get(i);
            assertEquals(
                    exp.getClass(),
                    act.getClass(),
                    "Event type mismatch at index " + i
                            + ": expected " + exp.getClass().getSimpleName()
                            + " but got " + act.getClass().getSimpleName()
            );
        }

        // Verify TickStarted/TickFinished carry the correct tick numbers in order
        int eventIndex = 2; // skip EngineInitialized, EngineStarted
        for (long tickNum = 1; tickNum <= MAX_TICK; tickNum++) {
            EngineEvent tickStarted = receivedEvents.get(eventIndex++);
            EngineEvent tickFinished = receivedEvents.get(eventIndex++);

            assertInstanceOf(
                    EngineEvent.TickStarted.class,
                    tickStarted,
                    "Expected TickStarted at tick " + tickNum
            );
            assertInstanceOf(
                    EngineEvent.TickFinished.class,
                    tickFinished,
                    "Expected TickFinished at tick " + tickNum
            );

            assertEquals(
                    tickNum,
                    ((EngineEvent.TickStarted) tickStarted).tick().number(),
                    "TickStarted has wrong tick number at position " + (eventIndex - 2)
            );
            assertEquals(
                    tickNum,
                    ((EngineEvent.TickFinished) tickFinished).tick().number(),
                    "TickFinished has wrong tick number at position " + (eventIndex - 1)
            );
        }

        // ── Assert: no System.out output (Requirement 9.8) ─────────────────
        String stdout = capturedOut.toString();
        assertTrue(
                stdout.isEmpty(),
                "No System.out.println should be written during the run, "
                        + "but got: \"" + stdout + "\""
        );
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Builds the expected event list for a run of {@code maxTick} ticks:
     * {@code EngineInitialized, EngineStarted, (TickStarted, TickFinished) × maxTick, EngineStopped}.
     */
    private static List<EngineEvent> buildExpectedEventSequence(long maxTick) {
        List<EngineEvent> events = new ArrayList<>();
        events.add(new EngineEvent.EngineInitialized());
        events.add(new EngineEvent.EngineStarted());
        // Placeholder Tick — only the event *type* is checked against this list;
        // the actual tick number/time is verified in the loop above.
        Tick placeholder = new Tick(0L, 0L);
        for (long i = 0; i < maxTick; i++) {
            events.add(new EngineEvent.TickStarted(placeholder));
            events.add(new EngineEvent.TickFinished(placeholder));
        }
        events.add(new EngineEvent.EngineStopped());
        return events;
    }
}
