package vn.aion.tick;

import java.util.concurrent.TimeUnit;

/**
 * Drives the simulation tick loop.
 *
 * <p>Each iteration of the loop constructs a {@link Tick}, dispatches it to the
 * registered {@link TickListener}, and sleeps for one tick duration before the
 * next iteration. The loop exits when any of the following occurs:</p>
 * <ul>
 *   <li>{@link #stop()} is called (sets {@code running = false})</li>
 *   <li>The configured {@link StopCondition} returns {@code true}</li>
 *   <li>The thread is interrupted during sleep or while waiting in pause</li>
 * </ul>
 *
 * <p>Pause/resume is cooperative: {@link #pause()} sets a flag that causes the
 * loop thread to block inside a {@code synchronized} wait at the top of each
 * iteration. {@link #resume()} clears the flag and wakes the waiting thread via
 * {@link Object#notifyAll()}. Callers must invoke {@code pause()} and
 * {@code resume()} from a different thread than the one running {@link #start()}.
 * </p>
 */
public class TickLoop {

    private final TickRate tickRate;
    private final TickListener listener;
    private final StopCondition stopCondition;
    private final SimulationClock clock;
    private final Object lock = new Object();

    private volatile boolean running;
    private volatile boolean paused;

    /**
     * Constructs a {@code TickLoop} with full control over time, stop condition,
     * and listener.
     *
     * @param tickRate      the tick rate that determines sleep duration per tick
     * @param listener      the listener that receives tick lifecycle callbacks
     * @param stopCondition the condition evaluated after each tick to decide
     *                      whether to halt; use {@link StopCondition#never()} for
     *                      unbounded runs
     * @param clock         the simulation clock used to compute
     *                      {@link Tick#simulationTimeNanos()} for each tick
     */
    public TickLoop(TickRate tickRate, TickListener listener,
                    StopCondition stopCondition, SimulationClock clock) {
        this.tickRate = tickRate;
        this.listener = listener;
        this.stopCondition = stopCondition;
        this.clock = clock;
    }

    /**
     * Starts the tick loop on the calling thread.
     *
     * <p>This method blocks until the loop exits. The loop exits when
     * {@link #stop()} is called, the {@link StopCondition} triggers, or the
     * thread is interrupted.</p>
     */
    public void start() {
        running = true;
        long tickNumber = 0;
        long tickDurationNanos = TimeUnit.SECONDS.toNanos(1) / tickRate.ticksPerSecond();

        while (running) {

            // Pause check — blocks without advancing the tick counter.
            synchronized (lock) {
                while (paused && running) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
            if (!running) break;

            Tick tick = new Tick(++tickNumber, clock.timeAt(tickNumber));

            listener.beforeTick(tick);
            listener.onTick(tick);
            listener.afterTick(tick);

            if (stopCondition.shouldStop(tick)) break;
            if (!running) break;

            try {
                TimeUnit.NANOSECONDS.sleep(tickDurationNanos);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * Requests the loop to stop.
     *
     * <p>Sets {@code running} to {@code false} and wakes any thread blocked in
     * the pause wait so it can observe the updated flag and exit cleanly. This
     * method is safe to call from any thread.</p>
     */
    public void stop() {
        running = false;
        synchronized (lock) {
            lock.notifyAll();
        }
    }

    /**
     * Pauses the loop after the current tick completes.
     *
     * <p>The loop thread will block at the top of the next iteration until
     * {@link #resume()} is called. This method is safe to call from any thread,
     * including a {@link TickListener} callback.</p>
     */
    public void pause() {
        paused = true;
    }

    /**
     * Resumes a paused loop.
     *
     * <p>Clears the pause flag and wakes the loop thread via
     * {@link Object#notifyAll()}. Has no effect if the loop is not currently
     * paused. This method is safe to call from any thread.</p>
     */
    public void resume() {
        synchronized (lock) {
            paused = false;
            lock.notifyAll();
        }
    }
}
