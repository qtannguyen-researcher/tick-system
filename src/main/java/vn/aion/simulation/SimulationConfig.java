package vn.aion.simulation;

import vn.aion.tick.TickRate;

/**
 * Immutable configuration value object for the simulation engine.
 *
 * <p>All configuration knobs are externalised here so that the engine
 * contains no hardcoded constants.
 *
 * @param tickRate   the tick rate for the simulation (ticks per second)
 * @param maxTick    the maximum tick number at which the engine stops;
 *                   {@code 0} means unlimited
 * @param verbose    whether debug-level log messages should be emitted
 * @param autoStart  whether the engine should start immediately when the
 *                   runner's {@code run()} is called, without requiring a
 *                   separate start action
 */
public record SimulationConfig(
        TickRate tickRate,
        long maxTick,
        boolean verbose,
        boolean autoStart
) {

    /**
     * Returns a {@code SimulationConfig} with sensible defaults:
     * 20 TPS, unlimited ticks, quiet logging, and no auto-start.
     *
     * @return a default {@code SimulationConfig} instance
     */
    public static SimulationConfig defaults() {
        return new SimulationConfig(new TickRate(20), 0L, false, false);
    }
}
