package vn.aion.tick;

/**
 * An immutable value object representing the target execution rate of the tick loop.
 *
 * <p>The tick rate is expressed in ticks per second (TPS). A value of {@code 20}
 * means the engine aims to execute 20 ticks every second, with each tick spanning
 * {@code 1_000_000_000 / ticksPerSecond} nanoseconds of simulation time.
 *
 * <p>The {@code ticksPerSecond} value must be greater than zero.
 *
 * @param ticksPerSecond the number of ticks to execute per second; must be positive
 */
public record TickRate(
        int ticksPerSecond
) {
}
