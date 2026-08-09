package vn.aion.module;

/**
 * Lifecycle contract for engine extensions.
 *
 * <p>Modules must not reference each other, {@code ModuleManager}, or
 * {@code SimulationEngine}. Each module is responsible solely for its
 * own initialization and cleanup.
 */
public interface Module {

    /**
     * Initializes this module.
     *
     * <p>Called by {@code ModuleManager.initializeAll()} in registration order.
     * If this method throws, initialization halts and remaining modules are
     * not initialized.
     */
    void initialize();

    /**
     * Shuts down this module and releases any held resources.
     *
     * <p>Called by {@code ModuleManager.shutdownAll()} in reverse registration
     * order. Implementations should be tolerant of being shut down without a
     * prior successful {@code initialize()}.
     */
    void shutdown();
}
