package vn.aion.event;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.aion.simulation.SimulationConfig;
import vn.aion.simulation.SimulationEngineImpl;
import vn.aion.simulation.SimulationRunner;
import vn.aion.tick.TickRate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-Based Tests for engine event delivery.
 *
 * <p><strong>Property 6: All listeners receive all lifecycle events in order</strong><br>
 * <strong>Validates: Requirements 6.3, 6.4, 6.5, 6.6, 6.7, 6.8</strong></p>
 *
 * <p>For any number of registered {@link EngineEventListener} instances (1–5),
 * every listener shall receive the complete event sequence
 * {@code EngineInitialized → EngineStarted → 3×(TickStarted, TickFinished) → EngineStopped}
 * in that exact order for a 3-tick run.</p>
 *
 * <p><strong>Property 7: Faulty listener does not prevent remaining listeners from receiving events</strong><br>
 * <strong>Validates: Requirement 6.9</strong></p>
 *
 * <p>For a set of N listeners where the listener at a given index throws a
 * {@link RuntimeException} from every {@code onEvent()} call, all other listeners
 * still receive every event.</p>
 */
class EngineEventTest {

    /** Number of ticks the engine runs in these tests. */
    private static final long MAX_TICK = 3;

    /** Fast TPS so test execution time is negligible. */
    private static final int HIGH_TPS = 1_000;

    // ── Property 6 ──────────────────────────────────────────────────────────

    /**
     * Parameterises over listener-count values 1–5.
     *
     * <p>For each count, all listeners must receive the same complete sequence.
     */
    @ParameterizedTest(name = "listenerCount={0}: each listener must receive the full event sequence")
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void allListenersReceiveAllEventsInOrder(int listenerCount) {
        // ── Arrange ────────────────────────────────────────────────────────
        List<List<EngineEvent>> perListenerEvents = new ArrayList<>();
        List<EngineEventListener> listeners = new ArrayList<>();

        for (int i = 0; i < listenerCount; i++) {
            List<EngineEvent> events = new ArrayList<>();
            perListenerEvents.add(events);
            listeners.add(events::add);
        }

        SimulationConfig config = new SimulationConfig(
                new TickRate(HIGH_TPS),
                MAX_TICK,
                false,
                false
        );
        SimulationEngineImpl engine = new SimulationEngineImpl(config, listeners);
        SimulationRunner runner = new SimulationRunner(engine, config);

        // ── Act ────────────────────────────────────────────────────────────
        runner.run();

        // ── Assert ─────────────────────────────────────────────────────────
        List<Class<? extends EngineEvent>> expected = buildExpectedSequence(MAX_TICK);

        for (int listenerIdx = 0; listenerIdx < listenerCount; listenerIdx++) {
            List<EngineEvent> received = perListenerEvents.get(listenerIdx);

            assertEquals(
                    expected.size(),
                    received.size(),
                    "Listener " + listenerIdx + " received " + received.size()
                            + " events but expected " + expected.size()
            );

            for (int eventIdx = 0; eventIdx < expected.size(); eventIdx++) {
                assertEquals(
                        expected.get(eventIdx),
                        received.get(eventIdx).getClass(),
                        "Listener " + listenerIdx + ": event at index " + eventIdx
                                + " — expected " + expected.get(eventIdx).getSimpleName()
                                + " but got " + received.get(eventIdx).getClass().getSimpleName()
                );
            }

            // Verify TickStarted/TickFinished carry ascending, consecutive tick numbers.
            int idx = 2; // skip EngineInitialized, EngineStarted
            for (long tickNum = 1; tickNum <= MAX_TICK; tickNum++) {
                EngineEvent tickStarted  = received.get(idx++);
                EngineEvent tickFinished = received.get(idx++);

                assertEquals(
                        tickNum,
                        ((EngineEvent.TickStarted) tickStarted).tick().number(),
                        "Listener " + listenerIdx + ": TickStarted.tick().number() mismatch at tick " + tickNum
                );
                assertEquals(
                        tickNum,
                        ((EngineEvent.TickFinished) tickFinished).tick().number(),
                        "Listener " + listenerIdx + ": TickFinished.tick().number() mismatch at tick " + tickNum
                );
            }
        }
    }

    // ── Property 7 ──────────────────────────────────────────────────────────

    /**
     * Parameterises over a set of (listenerCount, faultyIndex) combinations, with
     * the faulty index cycling through every position in a 3-listener set.
     *
     * <p>For each combination, the faulty listener throws on every call; all
     * remaining listeners must still receive the complete event sequence.
     *
     * <p>The parameterised values encode {@code listenerCount * 10 + faultyIndex}
     * so a single {@code @ValueSource} can carry both dimensions compactly.
     */
    @ParameterizedTest(name = "listenerCount={0}, faultyIndex encoded — faulty listener must not block others")
    @ValueSource(ints = {
            // 2 listeners, faulty at index 0 or 1
            20, 21,
            // 3 listeners, faulty at index 0, 1, or 2
            30, 31, 32,
            // 4 listeners, faulty at index 0, 1, 2, or 3
            40, 41, 42, 43,
            // 5 listeners, faulty at any position
            50, 51, 52, 53, 54
    })
    void faultyListenerDoesNotBlockOtherListeners(int encoded) {
        int listenerCount = encoded / 10;
        int faultyIndex   = encoded % 10;

        // ── Arrange ────────────────────────────────────────────────────────
        List<List<EngineEvent>> perListenerEvents = new ArrayList<>();
        List<EngineEventListener> listeners = new ArrayList<>();

        for (int i = 0; i < listenerCount; i++) {
            List<EngineEvent> events = new ArrayList<>();
            perListenerEvents.add(events);

            final int idx = i;
            if (idx == faultyIndex) {
                // Always throws — simulates a broken listener.
                listeners.add(event -> {
                    throw new RuntimeException("Faulty listener at index " + idx);
                });
            } else {
                listeners.add(events::add);
            }
        }

        SimulationConfig config = new SimulationConfig(
                new TickRate(HIGH_TPS),
                MAX_TICK,
                false,
                false
        );
        SimulationEngineImpl engine = new SimulationEngineImpl(config, listeners);
        SimulationRunner runner = new SimulationRunner(engine, config);

        // ── Act — must complete without propagating the faulty listener's exception ──
        assertDoesNotThrow(runner::run,
                "runner.run() must not throw even when a listener throws on every event");

        // ── Assert: every non-faulty listener received all events ──────────
        List<Class<? extends EngineEvent>> expected = buildExpectedSequence(MAX_TICK);

        for (int listenerIdx = 0; listenerIdx < listenerCount; listenerIdx++) {
            if (listenerIdx == faultyIndex) {
                continue; // faulty listener's list stays empty — that's expected
            }

            List<EngineEvent> received = perListenerEvents.get(listenerIdx);

            assertEquals(
                    expected.size(),
                    received.size(),
                    "Non-faulty listener " + listenerIdx + " (faulty=" + faultyIndex
                            + "): received " + received.size()
                            + " events but expected " + expected.size()
            );

            for (int eventIdx = 0; eventIdx < expected.size(); eventIdx++) {
                assertEquals(
                        expected.get(eventIdx),
                        received.get(eventIdx).getClass(),
                        "Non-faulty listener " + listenerIdx + ": event at index " + eventIdx
                                + " — expected " + expected.get(eventIdx).getSimpleName()
                                + " but got " + received.get(eventIdx).getClass().getSimpleName()
                );
            }
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Builds the expected event-type sequence for a run of {@code maxTick} ticks:
     * {@code EngineInitialized, EngineStarted, maxTick × (TickStarted, TickFinished), EngineStopped}.
     */
    private static List<Class<? extends EngineEvent>> buildExpectedSequence(long maxTick) {
        List<Class<? extends EngineEvent>> seq = new ArrayList<>();
        seq.add(EngineEvent.EngineInitialized.class);
        seq.add(EngineEvent.EngineStarted.class);
        for (long i = 0; i < maxTick; i++) {
            seq.add(EngineEvent.TickStarted.class);
            seq.add(EngineEvent.TickFinished.class);
        }
        seq.add(EngineEvent.EngineStopped.class);
        return seq;
    }
}
