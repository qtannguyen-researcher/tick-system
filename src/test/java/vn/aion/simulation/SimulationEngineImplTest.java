package vn.aion.simulation;

import org.junit.jupiter.api.Test;
import vn.aion.enums.EngineState;
import vn.aion.event.EngineEvent;
import vn.aion.event.EngineEventListener;
import vn.aion.tick.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SimulationEngineImpl}.
 *
 * <p>Validates Requirements 4.2, 4.3, and 4.4:
 * <ul>
 *   <li>4.2 — {@code SimulationEngineImpl} accepts a {@code SimulationConfig} as a
 *       constructor parameter.</li>
 *   <li>4.3 — {@code initialize()} constructs the tick loop using the tick rate from
 *       {@code SimulationConfig}.</li>
 *   <li>4.4 — When {@code maxTick > 0}, a stop condition is created that halts the
 *       tick loop after exactly {@code maxTick} ticks.</li>
 * </ul>
 */
class SimulationEngineImplTest {

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Creates a fast config suitable for tests that run the tick loop to completion.
     * Using 1000 TPS keeps wall-clock time negligible while exercising real behaviour.
     *
     * @param maxTick 0 for unlimited, positive value to halt after that many ticks
     */
    private static SimulationConfig fastConfig(long maxTick) {
        return new SimulationConfig(new TickRate(1000), maxTick, false, false);
    }

    /** Returns a fresh engine wired with no event listeners. */
    private static SimulationEngineImpl freshEngine(long maxTick) {
        return new SimulationEngineImpl(fastConfig(maxTick), List.of());
    }

    // ── State-machine: happy path ─────────────────────────────────────────────

    /**
     * After construction the engine must be in the NEW state.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void constructor_initialState_isNew() {
        SimulationEngineImpl engine = freshEngine(1);
        assertEquals(EngineState.NEW, engine.getState());
    }

    /**
     * {@code initialize()} transitions the engine from NEW to INITIALIZED.
     *
     * <p><b>Validates: Requirements 4.2, 4.3</b>
     */
    @Test
    void initialize_fromNew_transitionsToInitialized() {
        SimulationEngineImpl engine = freshEngine(1);
        engine.initialize();
        assertEquals(EngineState.INITIALIZED, engine.getState());
    }

    /**
     * After {@code start()} returns (loop exited via maxTick stop condition) the
     * engine must still be in RUNNING state — the caller (SimulationRunner) is
     * responsible for calling {@code stop()} afterwards.
     *
     * <p><b>Validates: Requirements 4.2, 4.3, 4.4</b>
     */
    @Test
    void start_afterMaxTickLoopFinishes_stateIsRunning() {
        SimulationEngineImpl engine = freshEngine(3);
        engine.initialize();
        engine.start(); // blocks until stop condition fires after tick 3
        // TickLoop exits the while-loop on stopCondition; the engine state
        // was set to RUNNING before tickLoop.start() was called and is not
        // changed when the loop exits naturally — stop() must be called.
        assertEquals(EngineState.RUNNING, engine.getState());
    }

    /**
     * Full happy-path: NEW → INITIALIZED → RUNNING → STOPPED → TERMINATED.
     * The tick loop is driven to completion by maxTick so no extra thread is
     * needed.
     *
     * <p><b>Validates: Requirements 4.2, 4.3, 4.4</b>
     */
    @Test
    void fullLifecycle_stateTransitionsInOrder() {
        SimulationEngineImpl engine = freshEngine(3);

        assertEquals(EngineState.NEW, engine.getState(), "initial state");

        engine.initialize();
        assertEquals(EngineState.INITIALIZED, engine.getState(), "after initialize");

        engine.start();  // blocks; loop exits after tick 3
        assertEquals(EngineState.RUNNING, engine.getState(), "after start returns");

        engine.stop();
        assertEquals(EngineState.STOPPED, engine.getState(), "after stop");

        engine.shutdown();
        assertEquals(EngineState.TERMINATED, engine.getState(), "after shutdown");
    }

    // ── State-machine: out-of-order calls throw IllegalStateException ─────────

    /**
     * Calling {@code start()} before {@code initialize()} must throw.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void start_beforeInitialize_throwsIllegalStateException() {
        SimulationEngineImpl engine = freshEngine(1);
        assertThrows(IllegalStateException.class, engine::start);
    }

    /**
     * Calling {@code initialize()} a second time must throw.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void initialize_calledTwice_throwsIllegalStateException() {
        SimulationEngineImpl engine = freshEngine(1);
        engine.initialize();
        assertThrows(IllegalStateException.class, engine::initialize);
    }

    /**
     * Calling {@code stop()} while INITIALIZED (not yet started) must throw.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void stop_whileInitialized_throwsIllegalStateException() {
        SimulationEngineImpl engine = freshEngine(1);
        engine.initialize();
        assertThrows(IllegalStateException.class, engine::stop);
    }

    /**
     * Calling {@code shutdown()} while in state NEW (before stop) must throw.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void shutdown_beforeStop_throwsIllegalStateException() {
        SimulationEngineImpl engine = freshEngine(1);
        engine.initialize();
        engine.start();  // loop finishes naturally, state stays RUNNING
        assertThrows(IllegalStateException.class, engine::shutdown);
    }

    /**
     * Calling {@code shutdown()} from NEW state (never initialized) must throw.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void shutdown_fromNew_throwsIllegalStateException() {
        SimulationEngineImpl engine = freshEngine(1);
        assertThrows(IllegalStateException.class, engine::shutdown);
    }

    /**
     * Calling {@code stop()} after TERMINATED must throw.
     *
     * <p><b>Validates: Requirements 4.2</b>
     */
    @Test
    void stop_afterTerminated_throwsIllegalStateException() {
        SimulationEngineImpl engine = freshEngine(1);
        engine.initialize();
        engine.start();
        engine.stop();
        engine.shutdown();
        assertThrows(IllegalStateException.class, engine::stop);
    }

    // ── maxTick stop condition ────────────────────────────────────────────────

    /**
     * When {@code maxTick = N}, the tick loop must complete exactly N ticks.
     * Verified by counting {@link EngineEvent.TickFinished} events.
     *
     * <p><b>Validates: Requirements 4.4</b>
     */
    @Test
    void maxTick_positive_haltAfterExactlyNTicks() {
        final long maxTick = 5;
        AtomicLong tickCount = new AtomicLong(0);

        EngineEventListener counter = event -> {
            if (event instanceof EngineEvent.TickFinished) {
                tickCount.incrementAndGet();
            }
        };

        SimulationConfig config = new SimulationConfig(
                new TickRate(1000), maxTick, false, false
        );
        SimulationEngineImpl engine = new SimulationEngineImpl(config, List.of(counter));

        engine.initialize();
        engine.start();  // blocks until stop condition fires

        assertEquals(maxTick, tickCount.get(),
                "Engine must execute exactly maxTick ticks when maxTick > 0");
    }

    /**
     * The last {@link EngineEvent.TickFinished} event must carry the tick number
     * equal to {@code maxTick}, confirming the loop did not overshoot.
     *
     * <p><b>Validates: Requirements 4.4</b>
     */
    @Test
    void maxTick_positive_lastTickNumberEqualsMaxTick() {
        final long maxTick = 7;
        List<Long> finishedTickNumbers = new ArrayList<>();

        EngineEventListener recorder = event -> {
            if (event instanceof EngineEvent.TickFinished tf) {
                finishedTickNumbers.add(tf.tick().number());
            }
        };

        SimulationConfig config = new SimulationConfig(
                new TickRate(1000), maxTick, false, false
        );
        SimulationEngineImpl engine = new SimulationEngineImpl(config, List.of(recorder));

        engine.initialize();
        engine.start();

        assertFalse(finishedTickNumbers.isEmpty(), "At least one tick must have fired");
        assertEquals(maxTick, finishedTickNumbers.getLast(),
                "Last TickFinished must carry tick number == maxTick");
    }

    /**
     * The tick numbers in {@link EngineEvent.TickFinished} events must be
     * consecutive starting from 1, confirming no ticks are skipped or repeated.
     *
     * <p><b>Validates: Requirements 4.3, 4.4</b>
     */
    @Test
    void maxTick_positive_tickNumbersAreConsecutiveFromOne() {
        final long maxTick = 4;
        List<Long> finishedTickNumbers = new ArrayList<>();

        EngineEventListener recorder = event -> {
            if (event instanceof EngineEvent.TickFinished tf) {
                finishedTickNumbers.add(tf.tick().number());
            }
        };

        SimulationConfig config = new SimulationConfig(
                new TickRate(1000), maxTick, false, false
        );
        SimulationEngineImpl engine = new SimulationEngineImpl(config, List.of(recorder));

        engine.initialize();
        engine.start();

        assertEquals(maxTick, finishedTickNumbers.size(), "Tick count must equal maxTick");
        for (int i = 0; i < finishedTickNumbers.size(); i++) {
            assertEquals(i + 1L, finishedTickNumbers.get(i),
                    "Tick number at index " + i + " must be " + (i + 1));
        }
    }
}
