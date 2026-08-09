package vn.aion.simulation;

import vn.aion.logging.SimulationLogger;

/**
 * Orchestrates the {@link SimulationEngine} lifecycle so {@code Main} stays minimal.
 *
 * <p>Accepts a pre-built {@link SimulationEngine} and a {@link SimulationConfig} by
 * constructor injection. Calling {@link #run()} drives the full lifecycle:
 * {@code initialize → start → stop → shutdown}. On any failure during
 * {@code initialize} or {@code start}, the error is logged, a best-effort cleanup
 * is attempted via {@code stop} and {@code shutdown}, and the exception is
 * rethrown wrapped in a {@link RuntimeException}.
 */
public final class SimulationRunner {

    private final SimulationEngine engine;
    private final SimulationLogger logger;

    /**
     * Constructs a {@code SimulationRunner} for the given engine and config.
     *
     * @param engine the simulation engine to orchestrate
     * @param config the simulation configuration; used to control logger verbosity
     */
    public SimulationRunner(SimulationEngine engine, SimulationConfig config) {
        this.engine = engine;
        this.logger = new SimulationLogger(SimulationRunner.class.getName(), config.verbose());
    }

    /**
     * Runs the complete engine lifecycle: {@code initialize → start → stop → shutdown}.
     *
     * <p>If {@code initialize()} or {@code start()} throws, the exception is logged,
     * {@code stop()} and {@code shutdown()} are called as cleanup (failures swallowed),
     * and the original exception is rethrown wrapped as a {@link RuntimeException}.
     *
     * @throws RuntimeException if the engine lifecycle fails
     */
    public void run() {
        try {
            engine.initialize();
            engine.start();
        } catch (Exception e) {
            logger.error("Engine lifecycle failed", e);
            safeStop();
            throw new RuntimeException("Simulation failed", e);
        }
        safeStop();
    }

    private void safeStop() {
        try { engine.stop(); } catch (Exception ignored) {}
        try { engine.shutdown(); } catch (Exception ignored) {}
    }
}
