package vn.aion;

import vn.aion.simulation.SimulationConfig;
import vn.aion.simulation.SimulationEngineImpl;
import vn.aion.simulation.SimulationRunner;

import java.util.List;

public final class Main {

    public static void main(String[] args) {
        SimulationConfig config = SimulationConfig.defaults();
        SimulationEngineImpl engine = new SimulationEngineImpl(config, List.of());
        SimulationRunner runner = new SimulationRunner(engine, config);
        runner.run();
    }
}
