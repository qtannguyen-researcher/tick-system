package vn.aion.module;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.aion.logging.SimulationLogger;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property tests for {@link ModuleManager}.
 *
 * <p>Covers:
 * <ul>
 *   <li>Property 8 — lifecycle order (Requirements 7.2, 7.3, 7.4)</li>
 *   <li>Property 9 — initialization failure halts remaining modules (Requirements 7.6)</li>
 *   <li>Property 10 — shutdown failure does not prevent remaining shutdowns (Requirements 7.7)</li>
 * </ul>
 */
class ModuleManagerTest {

    // -------------------------------------------------------------------------
    // Tracking Module implementation
    // -------------------------------------------------------------------------

    /**
     * A {@link Module} that records the order in which its lifecycle methods
     * are called, and can be configured to throw on either call.
     */
    static class TrackingModule implements Module {

        final int index;
        final List<String> callLog;
        final boolean throwOnInitialize;
        final boolean throwOnShutdown;

        TrackingModule(int index, List<String> callLog,
                       boolean throwOnInitialize, boolean throwOnShutdown) {
            this.index = index;
            this.callLog = callLog;
            this.throwOnInitialize = throwOnInitialize;
            this.throwOnShutdown = throwOnShutdown;
        }

        @Override
        public void initialize() {
            callLog.add("init:" + index);
            if (throwOnInitialize) {
                throw new RuntimeException("initialize failed for module " + index);
            }
        }

        @Override
        public void shutdown() {
            callLog.add("shutdown:" + index);
            if (throwOnShutdown) {
                throw new RuntimeException("shutdown failed for module " + index);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Creates a non-verbose logger suitable for tests. */
    private static SimulationLogger testLogger() {
        return new SimulationLogger("ModuleManagerTest", false);
    }

    /**
     * Builds a {@link ModuleManager} with {@code n} normal (non-throwing)
     * {@link TrackingModule}s and returns both the manager and the shared
     * call-log.
     */
    private static ModuleManagerFixture buildNormalFixture(int n) {
        List<String> log = new ArrayList<>();
        ModuleManager manager = new ModuleManager(testLogger());
        for (int i = 0; i < n; i++) {
            manager.register(new TrackingModule(i, log, false, false));
        }
        return new ModuleManagerFixture(manager, log);
    }

    record ModuleManagerFixture(ModuleManager manager, List<String> log) {}

    // -------------------------------------------------------------------------
    // Property 8: Module lifecycle order is registration order and reverse
    // Validates: Requirements 7.2, 7.3, 7.4
    // -------------------------------------------------------------------------

    /**
     * For any N modules in [1..10]: {@code initializeAll()} invokes
     * {@code initialize()} in registration order (indices 0 → N-1).
     *
     * <p>Validates: Requirements 7.2, 7.3
     */
    @ParameterizedTest(name = "initializeAll() uses registration order for N={0} modules")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property8_initializeAll_callsModulesInRegistrationOrder(int n) {
        // Validates: Requirements 7.2, 7.3
        ModuleManagerFixture fixture = buildNormalFixture(n);

        fixture.manager().initializeAll();

        List<String> expected = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            expected.add("init:" + i);
        }
        assertEquals(expected, fixture.log(),
                "initializeAll() must call initialize() in registration order 0.." + (n - 1));
    }

    /**
     * For any N modules in [1..10]: {@code shutdownAll()} invokes
     * {@code shutdown()} in reverse registration order (indices N-1 → 0).
     *
     * <p>Validates: Requirements 7.2, 7.4
     */
    @ParameterizedTest(name = "shutdownAll() uses reverse registration order for N={0} modules")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property8_shutdownAll_callsModulesInReverseRegistrationOrder(int n) {
        // Validates: Requirements 7.2, 7.4
        ModuleManagerFixture fixture = buildNormalFixture(n);

        fixture.manager().shutdownAll();

        List<String> expected = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            expected.add("shutdown:" + i);
        }
        assertEquals(expected, fixture.log(),
                "shutdownAll() must call shutdown() in reverse registration order " + (n - 1) + "..0");
    }

    // -------------------------------------------------------------------------
    // Property 9: Module initialization failure halts remaining modules
    // Validates: Requirements 7.6
    // -------------------------------------------------------------------------

    /**
     * For every failing index I in a list of N modules [1..10]:
     * when {@code module[I].initialize()} throws, {@code initializeAll()} propagates
     * the exception and modules at I+1..N-1 never have {@code initialize()} called.
     *
     * <p>Validates: Requirements 7.6
     */
    @ParameterizedTest(name = "initializeAll() halts after failure at module index 0 with N={0} modules")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property9_initializeAll_haltAfterFailure_firstModule(int n) {
        // Validates: Requirements 7.6
        verifyInitHaltsAtIndex(n, 0);
    }

    @ParameterizedTest(name = "initializeAll() halts after failure at middle module with N={0} modules")
    @ValueSource(ints = {2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property9_initializeAll_haltAfterFailure_middleModule(int n) {
        // Validates: Requirements 7.6
        verifyInitHaltsAtIndex(n, n / 2);
    }

    @ParameterizedTest(name = "initializeAll() halts after failure at last module with N={0} modules")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property9_initializeAll_haltAfterFailure_lastModule(int n) {
        // Validates: Requirements 7.6
        verifyInitHaltsAtIndex(n, n - 1);
    }

    /**
     * Helper: builds a manager with {@code n} modules where module at
     * {@code failingIndex} throws on {@code initialize()}, then asserts that:
     * <ol>
     *   <li>The exception propagates out of {@code initializeAll()}.</li>
     *   <li>Modules at indices {@code failingIndex+1..n-1} were never initialized.</li>
     * </ol>
     */
    private void verifyInitHaltsAtIndex(int n, int failingIndex) {
        List<String> log = new ArrayList<>();
        ModuleManager manager = new ModuleManager(testLogger());
        for (int i = 0; i < n; i++) {
            boolean shouldFail = (i == failingIndex);
            manager.register(new TrackingModule(i, log, shouldFail, false));
        }

        // Exception must propagate
        assertThrows(RuntimeException.class, manager::initializeAll,
                "initializeAll() must propagate the exception thrown by module " + failingIndex);

        // Modules after the failing one must not have been called
        for (int i = failingIndex + 1; i < n; i++) {
            assertFalse(log.contains("init:" + i),
                    "module " + i + " must NOT have had initialize() called after failure at " + failingIndex);
        }
    }

    // -------------------------------------------------------------------------
    // Property 10: Module shutdown failure does not prevent remaining shutdowns
    // Validates: Requirements 7.7
    // -------------------------------------------------------------------------

    /**
     * For every failing index I in a list of N modules [1..10]:
     * when {@code module[I].shutdown()} throws, all other modules still have
     * {@code shutdown()} called.
     *
     * <p>Validates: Requirements 7.7
     */
    @ParameterizedTest(name = "shutdownAll() continues after failure at module index 0 with N={0} modules")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property10_shutdownAll_continuesAfterFailure_firstModule(int n) {
        // Validates: Requirements 7.7
        verifyShutdownContinuesAtIndex(n, 0);
    }

    @ParameterizedTest(name = "shutdownAll() continues after failure at middle module with N={0} modules")
    @ValueSource(ints = {2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property10_shutdownAll_continuesAfterFailure_middleModule(int n) {
        // Validates: Requirements 7.7
        verifyShutdownContinuesAtIndex(n, n / 2);
    }

    @ParameterizedTest(name = "shutdownAll() continues after failure at last module with N={0} modules")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void property10_shutdownAll_continuesAfterFailure_lastModule(int n) {
        // Validates: Requirements 7.7
        verifyShutdownContinuesAtIndex(n, n - 1);
    }

    /**
     * Helper: builds a manager with {@code n} modules where module at
     * {@code failingIndex} throws on {@code shutdown()}, then asserts that:
     * <ol>
     *   <li>All modules except the failing one still had {@code shutdown()} called.</li>
     *   <li>No exception escapes {@code shutdownAll()}.</li>
     * </ol>
     */
    private void verifyShutdownContinuesAtIndex(int n, int failingIndex) {
        List<String> log = new ArrayList<>();
        ModuleManager manager = new ModuleManager(testLogger());
        for (int i = 0; i < n; i++) {
            boolean shouldFail = (i == failingIndex);
            manager.register(new TrackingModule(i, log, false, shouldFail));
        }

        // No exception must escape shutdownAll()
        assertDoesNotThrow(manager::shutdownAll,
                "shutdownAll() must not propagate exceptions; it should log and continue");

        // Every module must have had shutdown() called (the failing one still logs before throwing)
        for (int i = 0; i < n; i++) {
            assertTrue(log.contains("shutdown:" + i),
                    "module " + i + " must have had shutdown() called even though module "
                            + failingIndex + " threw");
        }
    }
}
