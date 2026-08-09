package vn.aion.tick;

/**
 * An immutable snapshot of a single simulation tick.
 *
 * <p>Each tick carries a monotonically increasing {@link #number} and the
 * corresponding simulation time in nanoseconds as computed by
 * {@code SimulationClock.timeAt(number)}. Ticks are created once per iteration
 * by the tick loop and passed to every {@link TickListener} callback in that
 * iteration.
 *
 * @param number              the 1-based ordinal of this tick within the current run
 * @param simulationTimeNanos the simulation time at this tick in nanoseconds,
 *                            equal to {@code number × (1_000_000_000 / ticksPerSecond)}
 */
public record Tick(
        long number,
        long simulationTimeNanos
) {
}
