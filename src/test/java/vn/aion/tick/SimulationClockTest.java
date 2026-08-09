package vn.aion.tick;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

/**
 * Property-based style tests for {@link SimulationClock}.
 *
 * <p><b>Property 1 — SimulationClock time formula</b><br>
 * Validates: Requirements 1.1, 1.4
 *
 * <p>For any valid TPS ∈ [1, 1000] and any non-negative tick number N ∈ [0, 1_000_000]:
 * <ol>
 *   <li>{@code clock.timeAt(N) == N * (1_000_000_000L / tps)}</li>
 *   <li>{@code clock.timeAt(N + 1) - clock.timeAt(N) == 1_000_000_000L / tps} (uniform step size)</li>
 * </ol>
 *
 * <p>Because exhaustive iteration over the full Cartesian product (~1 billion combinations)
 * would be prohibitively slow, representative samples are drawn: 20 TPS values spread across
 * [1, 1000] and 20 tick-number values spread across [0, 1_000_000].
 */
class SimulationClockTest {

    // -------------------------------------------------------------------------
    // Sampling helpers
    // -------------------------------------------------------------------------

    /** 20 representative TPS values sampled from [1, 1000]. */
    private static int[] sampleTps() {
        return new int[]{
            1, 2, 5, 10, 20, 25, 30, 50, 60, 100,
            120, 200, 250, 300, 500, 600, 720, 800, 900, 1000
        };
    }

    /** 20 representative tick numbers sampled from [0, 1_000_000]. */
    private static long[] sampleTicks() {
        return new long[]{
            0L, 1L, 2L, 10L, 100L, 500L, 1_000L, 5_000L, 10_000L, 50_000L,
            100_000L, 200_000L, 300_000L, 400_000L, 500_000L, 600_000L,
            700_000L, 800_000L, 999_999L, 1_000_000L
        };
    }

    // -------------------------------------------------------------------------
    // Argument provider: one entry per (tps, tickNumber) pair
    // -------------------------------------------------------------------------

    static Stream<Arguments> tpsAndTickArgs() {
        int[] tpsSamples = sampleTps();
        long[] tickSamples = sampleTicks();

        Stream.Builder<Arguments> builder = Stream.builder();

        for (int tps : tpsSamples) {
            for (long tick : tickSamples) {
                builder.accept(Arguments.of((long) tps, tick));
            }
        }

        return builder.build();
    }

    // -------------------------------------------------------------------------
    // Property 1a: timeAt(N) == N * (1_000_000_000L / tps)
    // Validates: Requirements 1.1, 1.4
    // -------------------------------------------------------------------------

    /**
     * Validates: Requirements 1.1, 1.4
     *
     * <p>Property 1 (absolute formula): {@code clock.timeAt(N) == N * (1_000_000_000L / tps)}.
     */
    @ParameterizedTest(name = "tps={0}, tick={1}: timeAt(N) == N * nanosPerTick")
    @MethodSource("tpsAndTickArgs")
    void timeAtN_equalsN_times_nanosPerTick(long tps, long tickNumber) {
        // Validates: Requirements 1.1, 1.4 — Property 1: SimulationClock time formula
        SimulationClock clock = new SimulationClock(new TickRate((int) tps));
        long nanosPerTick = 1_000_000_000L / tps;

        long expected = tickNumber * nanosPerTick;
        long actual = clock.timeAt(tickNumber);

        org.junit.jupiter.api.Assertions.assertEquals(
            expected, actual,
            () -> String.format(
                "timeAt(%d) should be %d for tps=%d (nanosPerTick=%d), but was %d",
                tickNumber, expected, tps, nanosPerTick, actual));
    }

    // -------------------------------------------------------------------------
    // Property 1b: timeAt(N+1) - timeAt(N) == 1_000_000_000L / tps (uniform step)
    // Validates: Requirements 1.1, 1.4
    // -------------------------------------------------------------------------

    /**
     * Validates: Requirements 1.1, 1.4
     *
     * <p>Property 1 (uniform step size): {@code clock.timeAt(N+1) - clock.timeAt(N) == 1_000_000_000L / tps}.
     */
    @ParameterizedTest(name = "tps={0}, tick={1}: timeAt(N+1) - timeAt(N) == nanosPerTick")
    @MethodSource("tpsAndTickArgs")
    void stepBetweenConsecutiveTicks_equalsNanosPerTick(long tps, long tickNumber) {
        // Validates: Requirements 1.1, 1.4 — Property 1: SimulationClock time formula (uniform step)
        SimulationClock clock = new SimulationClock(new TickRate((int) tps));
        long nanosPerTick = 1_000_000_000L / tps;

        long step = clock.timeAt(tickNumber + 1) - clock.timeAt(tickNumber);

        org.junit.jupiter.api.Assertions.assertEquals(
            nanosPerTick, step,
            () -> String.format(
                "Step from tick %d to %d should be %d for tps=%d, but was %d",
                tickNumber, tickNumber + 1, nanosPerTick, tps, step));
    }
}
