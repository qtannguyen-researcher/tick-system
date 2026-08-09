package vn.aion.tick;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Property-Based Test for StopCondition halting behaviour.
 *
 * <p><strong>Property 2: StopCondition halts loop at exactly maxTick</strong></p>
 *
 * <p><strong>Validates: Requirements 2.2, 4.4</strong></p>
 *
 * <p>For any positive tick count N, a {@link TickLoop} configured with
 * {@link StopCondition#afterTick(long)} shall invoke
 * {@link TickListener#afterTick(Tick)} exactly N times before the loop
 * exits naturally (without external {@link TickLoop#stop()} calls).</p>
 */
class TickLoopStopConditionTest {

    /** High TPS keeps actual sleep time negligible so tests run fast. */
    private static final int HIGH_TPS = 1_000;

    /** Maximum time to wait for the loop thread to finish, in seconds. */
    private static final long THREAD_JOIN_TIMEOUT_SEC = 10;

    /**
     * For each value of N, runs the loop with {@code StopCondition.afterTick(N)}
     * and asserts that {@code afterTick} was called exactly N times.
     *
     * <p>The parameterised values cover the boundaries (1, 2) and a spread of
     * interior values up to the specified maximum of 50, giving broad coverage
     * without excessive test time.</p>
     */
    @ParameterizedTest(name = "stopAfterTick={0}: afterTick must be called exactly {0} times")
    @ValueSource(longs = {1, 2, 3, 5, 10, 20, 30, 50})
    void stopConditionHaltsLoopAtExactlyMaxTick(long maxTick) throws InterruptedException {
        TickRate tickRate = new TickRate(HIGH_TPS);
        SimulationClock clock = new SimulationClock(tickRate);
        StopCondition stopCondition = StopCondition.afterTick(maxTick);

        AtomicLong afterTickCount = new AtomicLong(0);

        TickListener countingListener = new TickListener() {
            @Override
            public void beforeTick(Tick tick) {
                // no-op
            }

            @Override
            public void onTick(Tick tick) {
                // no-op
            }

            @Override
            public void afterTick(Tick tick) {
                afterTickCount.incrementAndGet();
            }
        };

        TickLoop tickLoop = new TickLoop(tickRate, countingListener, stopCondition, clock);

        Thread loopThread = new Thread(tickLoop::start, "tick-loop-stop-test-" + maxTick);
        loopThread.setDaemon(true);
        loopThread.start();

        // The loop must exit on its own when the StopCondition fires.
        // No external stop() call is made — the loop should terminate naturally.
        boolean finished = waitForThread(loopThread, THREAD_JOIN_TIMEOUT_SEC);

        assertTrue(finished,
                "TickLoop did not terminate within " + THREAD_JOIN_TIMEOUT_SEC
                + "s for maxTick=" + maxTick + ". StopCondition may not be working.");

        assertEquals(maxTick, afterTickCount.get(),
                "Expected afterTick to be called exactly " + maxTick
                + " times, but was called " + afterTickCount.get() + " times.");
    }

    private static boolean waitForThread(Thread thread, long timeoutSeconds)
            throws InterruptedException {
        thread.join(TimeUnit.SECONDS.toMillis(timeoutSeconds));
        return !thread.isAlive();
    }
}
