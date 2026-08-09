package vn.aion.module;

import vn.aion.logging.SimulationLogger;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the lifecycle of all registered {@link Module} instances.
 *
 * <p>Modules are initialized in registration order and shut down in reverse
 * registration order. This class is intentionally final; its behaviour must
 * not be overridden by subclasses.
 *
 * <p>Thread safety: this class is not thread-safe. All calls must be made
 * from the same thread that drives the engine lifecycle.
 */
public final class ModuleManager {

    private final List<Module> modules = new ArrayList<>();
    private final SimulationLogger logger;

    /**
     * Constructs a {@code ModuleManager} with the given logger used to report
     * shutdown failures.
     *
     * @param logger the logger to use when a module's {@code shutdown()} throws;
     *               must not be {@code null}
     */
    public ModuleManager(SimulationLogger logger) {
        this.logger = logger;
    }

    /**
     * Registers a module for lifecycle management. Modules are appended in
     * the order this method is called; that order determines initialization
     * sequence and the reverse determines shutdown sequence.
     *
     * @param module the module to register; must not be {@code null}
     */
    public void register(Module module) {
        modules.add(module);
    }

    /**
     * Initializes all registered modules in registration order.
     *
     * <p>If any module's {@link Module#initialize()} throws, the exception is
     * propagated immediately and no subsequent modules are initialized.
     */
    public void initializeAll() {
        for (Module module : modules) {
            module.initialize();
        }
    }

    /**
     * Shuts down all registered modules in reverse registration order.
     *
     * <p>If a module's {@link Module#shutdown()} throws, the exception is
     * logged via {@link SimulationLogger#error(String, Throwable)} and shutdown
     * continues with the remaining modules. No exception escapes this method.
     */
    public void shutdownAll() {
        for (int i = modules.size() - 1; i >= 0; i--) {
            try {
                modules.get(i).shutdown();
            } catch (Exception e) {
                logger.error("Module.shutdown() threw exception", e);
            }
        }
    }
}
