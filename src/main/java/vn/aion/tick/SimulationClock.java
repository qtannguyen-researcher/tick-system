package vn.aion.tick;

/**
 * Computes deterministic simulation time from a tick number and tick rate.
 *
 * <p>Time is expressed in nanoseconds and is calculated purely from the tick
 * number and the configured {@link TickRate}. No wall-clock source is ever
 * read, making simulation time fully deterministic and reproducible.
 */
public final class SimulationClock {

    private final long nanosPerTick;

    /**
     * Constructs a {@code SimulationClock} for the given tick rate.
     *
     * @param tickRate the tick rate that determines how many nanoseconds
     *                 elapse per tick; must have a positive
     *                 {@code ticksPerSecond} value
     */
    public SimulationClock(TickRate tickRate) {
        this.nanosPerTick = 1_000_000_000L / tickRate.ticksPerSecond();
    }

    /**
     * Returns the simulation time in nanoseconds at the given tick number.
     *
     * <p>The value is computed as {@code tickNumber * (1_000_000_000 / ticksPerSecond)}.
     * Successive tick numbers always produce monotonically increasing values
     * separated by exactly {@code nanosPerTick} nanoseconds.
     *
     * @param tickNumber the tick number; must be non-negative
     * @return simulation time in nanoseconds for {@code tickNumber}
     */
    public long timeAt(long tickNumber) {
        return tickNumber * nanosPerTick;
    }
}
