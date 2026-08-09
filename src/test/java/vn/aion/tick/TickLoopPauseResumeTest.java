package vn.aion.tick;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-Based Test for pause/resume tick counter preservation.
 *
 * <p><strong>Property 3: Pause preserves tick counter across resume</strong></p>
 *
 * <p><strong>Validates: Requirements 3.2, 3.3, 3.4, 3.5</strong></p>
 *
 * <p>For a range of pause-after-tick values N, verifies that:</p>
 * <ul>
 *   <li>No callbacks fire while the loop is paused (Req 3.3, 3.4)</li>
 *   <li>After resume, the first tick number is exactly N+1 (Req 3.2, 3.5)</li>
 * </ul>
 */
class TickLoopPauseResumeTest {

    private static final int HIGH_TPS = 1000;
    private static final long PAUSE_OBSERVE_MS = 50;
    private static final long LATCH_TIMEOUT_SEC = 5;

    private Thread loopThread;
    private TickLoop tickLoop;

    @AfterEach
    void tearDown() throws InterruptedException {
        if (tickLoop != null) {
            tickLoop.stop();
        }
        if (loopThread != null && loopThread.isAlive()) {
            loopThread.join(2000);
        }
    }

    /**
     * For each pause-after-tick value N, runs the TickLoop, pauses after tick N,
     * asserts no callbacks fire while paused, then resumes and asserts the next
     * tick is exactly N+1.
     */
    @ParameterizedTest(name = "pauseAfterTick={0}")
    @ValueSource(longs = {1, 2, 3, 5, 10})
    void pausePreservesTickCounterAcrossResume(long pauseAfterTick) throws InterruptedException {
        TickRate tickRate = new TickRate(HIGH_TPS);
        SimulationClock clock = new SimulationClock(tickRate);

        // Fires when afterTick for tick N has completed — test thread then pauses the loop.
        CountDownLatch pauseTriggerLatch = new CountDownLatch(1);
        // Fires when the first tick after resume completes its afterTick.
        CountDownLatch resumeTickLatch = new CountDownLatch(1);

        AtomicLong callbackCountWhilePaused = new AtomicLong(0);
        AtomicLong firstTickAfterResume = new AtomicLong(-1);

        // Bound the run so the loop doesn't hang if something goes wrong.
        StopCondition stopCondition = StopCondition.afterTick(pauseAfterTick + 100);

        TrackingListener listener = new TrackingListener(
                pauseAfterTick,
                pauseTriggerLatch,
                resumeTickLatch,
                callbackCountWhilePaused,
                firstTickAfterResume);

        tickLoop = new TickLoop(tickRate, listener, stopCondition, clock);
        // Give the listener a reference so it can call pause() from within afterTick.
        listener.setLoop(tickLoop);

        loopThread = new Thread(tickLoop::start, "tick-loop-test-" + pauseAfterTick);
        loopThread.setDaemon(true);
        loopThread.start();

        // Wait for the listener to have issued pause() from within afterTick(N).
        boolean pauseSignalled = pauseTriggerLatch.await(LATCH_TIMEOUT_SEC, TimeUnit.SECONDS);
        assertTrue(pauseSignalled, "Timed out waiting for tick " + pauseAfterTick + " to complete");

        // The loop is already paused (listener called pause() before counting down).
        // Open the observation window now.
        listener.openPauseWindow();

        // Observe for a brief period — no new callbacks should fire while paused.
        Thread.sleep(PAUSE_OBSERVE_MS);

        long callbacksDuringPause = callbackCountWhilePaused.get();
        assertEquals(0, callbacksDuringPause,
                "Expected no callbacks while paused, but got " + callbacksDuringPause
                + " (paused after tick " + pauseAfterTick + ")");

        // Resume and wait for the very next tick.
        tickLoop.resume();

        boolean resumeSignalled = resumeTickLatch.await(LATCH_TIMEOUT_SEC, TimeUnit.SECONDS);
        assertTrue(resumeSignalled, "Timed out waiting for first tick after resume");

        long nextTick = firstTickAfterResume.get();
        assertEquals(pauseAfterTick + 1, nextTick,
                "Expected first tick after resume to be " + (pauseAfterTick + 1)
                + " but was " + nextTick);

        tickLoop.stop();
        loopThread.join(2000);
    }

    /**
     * A {@link TickListener} that coordinates the test's pause-window observation.
     *
     * <p>The listener calls {@link TickLoop#pause()} directly from within
     * {@code afterTick(N)}, on the loop thread. Because {@link TickLoop#pause()}
     * is safe to call from a listener callback, this eliminates the race window
     * that would exist if the test thread called {@code pause()} after waking on
     * the latch — at 1000 TPS the loop can advance several ticks before the test
     * thread is scheduled.</p>
     *
     * <p>After issuing {@code pause()}, the listener counts down
     * {@code pauseTriggerLatch} to unblock the test thread. The test thread then
     * calls {@link #openPauseWindow()} and observes for PAUSE_OBSERVE_MS. Any
     * callback arriving in this window would violate Req 3.3 and 3.4.</p>
     *
     * <p>When the first post-resume tick completes its {@code afterTick} the latch
     * fires, letting the test assert that the tick number is exactly N+1 (Req 3.2,
     * 3.5).</p>
     */
    private static final class TrackingListener implements TickListener {

        private final long pauseAfterTick;
        private final CountDownLatch pauseTriggerLatch;
        private final CountDownLatch resumeTickLatch;
        private final AtomicLong callbackCountWhilePaused;
        private final AtomicLong firstTickAfterResume;

        /**
         * Set by the test thread before starting the loop thread, so the listener
         * can call {@link TickLoop#pause()} directly from within {@code afterTick}.
         * Calling {@code pause()} from the loop thread (inside a listener callback)
         * is explicitly supported by {@link TickLoop} and eliminates the race window
         * that would otherwise exist between the latch signal and the external
         * {@code pause()} call.
         */
        private volatile TickLoop loop;

        /** Set to true by the test thread once pause() has been issued. */
        private volatile boolean pauseWindowOpen = false;
        /** Becomes true once the first post-resume tick is recorded. */
        private volatile boolean resumeTickRecorded = false;

        TrackingListener(long pauseAfterTick,
                         CountDownLatch pauseTriggerLatch,
                         CountDownLatch resumeTickLatch,
                         AtomicLong callbackCountWhilePaused,
                         AtomicLong firstTickAfterResume) {
            this.pauseAfterTick = pauseAfterTick;
            this.pauseTriggerLatch = pauseTriggerLatch;
            this.resumeTickLatch = resumeTickLatch;
            this.callbackCountWhilePaused = callbackCountWhilePaused;
            this.firstTickAfterResume = firstTickAfterResume;
        }

        /** Must be called before the loop thread starts. */
        void setLoop(TickLoop loop) {
            this.loop = loop;
        }

        /**
         * Opens the observation window. Any callback arriving after this call
         * and before the resume tick is recorded counts as an illegal paused callback.
         */
        void openPauseWindow() {
            pauseWindowOpen = true;
        }

        @Override
        public void beforeTick(Tick tick) {
            countIfInPauseWindow();
        }

        @Override
        public void onTick(Tick tick) {
            countIfInPauseWindow();
        }

        @Override
        public void afterTick(Tick tick) {
            if (tick.number() == pauseAfterTick) {
                // Pause from within the loop thread — this is atomic from the loop's
                // perspective: the pause flag is set before this callback returns, so
                // the very next iteration will block before executing tick N+1.
                loop.pause();
                // Signal the test thread that the loop is now paused.
                pauseTriggerLatch.countDown();
                return;
            }

            if (pauseWindowOpen && !resumeTickRecorded && tick.number() > pauseAfterTick) {
                // First tick after resume — record it and unblock the test thread.
                resumeTickRecorded = true;
                firstTickAfterResume.set(tick.number());
                resumeTickLatch.countDown();
            } else {
                countIfInPauseWindow();
            }
        }

        private void countIfInPauseWindow() {
            if (pauseWindowOpen && !resumeTickRecorded) {
                callbackCountWhilePaused.incrementAndGet();
            }
        }
    }
}
