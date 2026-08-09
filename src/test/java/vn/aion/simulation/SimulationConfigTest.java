package vn.aion.simulation;

import org.junit.jupiter.api.Test;
import vn.aion.tick.TickRate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SimulationConfig}.
 *
 * <p>Validates Requirements 4.1 and 4.5:
 * <ul>
 *   <li>4.1 — {@code SimulationConfig} is an immutable value object with the four components.</li>
 *   <li>4.5 — {@code defaults()} returns the expected default values.</li>
 * </ul>
 */
class SimulationConfigTest {

    // -------------------------------------------------------------------------
    // defaults() — Requirement 4.5
    // -------------------------------------------------------------------------

    @Test
    void defaults_tickRate_is_20_tps() {
        SimulationConfig config = SimulationConfig.defaults();
        assertEquals(new TickRate(20), config.tickRate());
    }

    @Test
    void defaults_maxTick_is_zero() {
        SimulationConfig config = SimulationConfig.defaults();
        assertEquals(0L, config.maxTick());
    }

    @Test
    void defaults_verbose_is_false() {
        SimulationConfig config = SimulationConfig.defaults();
        assertFalse(config.verbose());
    }

    @Test
    void defaults_autoStart_is_false() {
        SimulationConfig config = SimulationConfig.defaults();
        assertFalse(config.autoStart());
    }

    // -------------------------------------------------------------------------
    // Record component round-trip — Requirement 4.1
    // -------------------------------------------------------------------------

    @Test
    void constructor_roundTrip_tickRate() {
        TickRate rate = new TickRate(60);
        SimulationConfig config = new SimulationConfig(rate, 100L, true, true);
        assertEquals(rate, config.tickRate());
    }

    @Test
    void constructor_roundTrip_maxTick() {
        SimulationConfig config = new SimulationConfig(new TickRate(20), 500L, false, false);
        assertEquals(500L, config.maxTick());
    }

    @Test
    void constructor_roundTrip_verbose_true() {
        SimulationConfig config = new SimulationConfig(new TickRate(20), 0L, true, false);
        assertTrue(config.verbose());
    }

    @Test
    void constructor_roundTrip_autoStart_true() {
        SimulationConfig config = new SimulationConfig(new TickRate(20), 0L, false, true);
        assertTrue(config.autoStart());
    }

    @Test
    void constructor_roundTrip_allComponents() {
        TickRate rate = new TickRate(30);
        SimulationConfig config = new SimulationConfig(rate, 999L, true, true);

        assertAll(
            () -> assertEquals(rate,   config.tickRate()),
            () -> assertEquals(999L,   config.maxTick()),
            () -> assertTrue(config.verbose()),
            () -> assertTrue(config.autoStart())
        );
    }
}
