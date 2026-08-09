package vn.aion.tick;

import vn.aion.logging.SimulationLogger;

public class LoggingTickListener implements TickListener {

    private final SimulationLogger logger;

    public LoggingTickListener(SimulationLogger logger) {
        this.logger = logger;
    }

    @Override
    public void beforeTick(Tick tick) {
        logger.info("[Before] Tick " + tick.number());
    }

    @Override
    public void onTick(Tick tick) {
        logger.info("[Running] Tick " + tick.number());
    }

    @Override
    public void afterTick(Tick tick) {
        logger.info("[After] Tick " + tick.number());
    }
}