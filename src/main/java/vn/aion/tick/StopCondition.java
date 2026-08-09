package vn.aion.tick;

/**
 * Determines whether the tick loop should halt after the current tick.
 *
 * <p>Implementations receive the completed {@link Tick} and return {@code true}
 * to signal that the loop should exit, or {@code false} to continue running.</p>
 *
 * <p>This is a {@code @FunctionalInterface}; callers may supply a lambda or
 * method reference wherever a {@code StopCondition} is expected.</p>
 */
@FunctionalInterface
public interface StopCondition {

    /**
     * Returns {@code true} if the tick loop should stop after the given tick.
     *
     * @param tick the tick that just completed
     * @return {@code true} to halt the loop; {@code false} to continue
     */
    boolean shouldStop(Tick tick);

    /**
     * Returns a {@code StopCondition} that never halts the loop.
     *
     * <p>Use this as the default when no explicit stop boundary is required,
     * preserving unbounded-run behaviour.</p>
     *
     * @return a condition that always returns {@code false}
     */
    static StopCondition never() {
        return tick -> false;
    }

    /**
     * Returns a {@code StopCondition} that halts the loop once the tick number
     * reaches or exceeds {@code maxTick}.
     *
     * <p>The loop will exit after completing the tick whose
     * {@link Tick#number()} is {@code >= maxTick}.</p>
     *
     * @param maxTick the inclusive upper bound on tick number
     * @return a condition that returns {@code true} when {@code tick.number() >= maxTick}
     */
    static StopCondition afterTick(long maxTick) {
        return tick -> tick.number() >= maxTick;
    }
}
