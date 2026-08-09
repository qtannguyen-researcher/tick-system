package vn.aion.tick;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link StopCondition}.
 *
 * <p>Covers:
 * <ul>
 *   <li>{@link StopCondition#never()} — always returns {@code false} (Requirements 2.1)</li>
 *   <li>{@link StopCondition#afterTick(long)} — returns {@code false} below the bound,
 *       {@code true} at or above it (Requirements 2.1, 2.4)</li>
 * </ul>
 */
class StopConditionTest {

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Creates a {@link Tick} with the given number and zero simulation time. */
    private static Tick tick(long number) {
        return new Tick(number, 0L);
    }

    // -------------------------------------------------------------------------
    // never() — Requirements 2.1
    // -------------------------------------------------------------------------

    /**
     * {@link StopCondition#never()} must return {@code false} for any tick number.
     *
     * <p>Validates: Requirements 2.1
     */
    @ParameterizedTest(name = "never() returns false for tick {0}")
    @ValueSource(longs = {0L, 1L, 100L, Long.MAX_VALUE})
    void never_alwaysReturnsFalse(long tickNumber) {
        // Validates: Requirements 2.1
        StopCondition condition = StopCondition.never();

        assertFalse(condition.shouldStop(tick(tickNumber)),
                () -> "never() should return false for tick " + tickNumber);
    }

    // -------------------------------------------------------------------------
    // afterTick(N) — Requirements 2.1, 2.4
    // -------------------------------------------------------------------------

    /**
     * Argument provider: pairs of (maxTick, tickNumber) where tickNumber < maxTick.
     * {@link StopCondition#afterTick(long)} must return {@code false} for these.
     */
    static Stream<Arguments> belowBoundCases() {
        return Stream.of(
                Arguments.of(1L, 0L),
                Arguments.of(10L, 0L),
                Arguments.of(10L, 9L),
                Arguments.of(100L, 1L),
                Arguments.of(100L, 99L)
        );
    }

    /**
     * {@link StopCondition#afterTick(long)} must return {@code false} when the
     * tick number is strictly less than {@code maxTick}.
     *
     * <p>Validates: Requirements 2.1, 2.4
     */
    @ParameterizedTest(name = "afterTick({0}) returns false for tick {1}")
    @MethodSource("belowBoundCases")
    void afterTick_returnsFalse_whenTickIsBeforeBound(long maxTick, long tickNumber) {
        // Validates: Requirements 2.1, 2.4
        StopCondition condition = StopCondition.afterTick(maxTick);

        assertFalse(condition.shouldStop(tick(tickNumber)),
                () -> "afterTick(" + maxTick + ") should return false for tick " + tickNumber);
    }

    /**
     * Argument provider: pairs of (maxTick, tickNumber) where tickNumber == maxTick.
     * {@link StopCondition#afterTick(long)} must return {@code true} at the exact boundary.
     */
    static Stream<Arguments> atBoundCases() {
        return Stream.of(
                Arguments.of(1L, 1L),
                Arguments.of(10L, 10L),
                Arguments.of(100L, 100L)
        );
    }

    /**
     * {@link StopCondition#afterTick(long)} must return {@code true} when the
     * tick number is exactly equal to {@code maxTick} (inclusive boundary).
     *
     * <p>Validates: Requirements 2.1, 2.4
     */
    @ParameterizedTest(name = "afterTick({0}) returns true for tick {1}")
    @MethodSource("atBoundCases")
    void afterTick_returnsTrue_whenTickEqualsMaxTick(long maxTick, long tickNumber) {
        // Validates: Requirements 2.1, 2.4
        StopCondition condition = StopCondition.afterTick(maxTick);

        assertTrue(condition.shouldStop(tick(tickNumber)),
                () -> "afterTick(" + maxTick + ") should return true for tick " + tickNumber);
    }

    /**
     * Argument provider: pairs of (maxTick, tickNumber) where tickNumber > maxTick.
     * {@link StopCondition#afterTick(long)} must return {@code true} past the boundary.
     */
    static Stream<Arguments> aboveBoundCases() {
        return Stream.of(
                Arguments.of(1L, 2L),
                Arguments.of(10L, 11L),
                Arguments.of(100L, 101L),
                Arguments.of(100L, 1_000L)
        );
    }

    /**
     * {@link StopCondition#afterTick(long)} must return {@code true} when the
     * tick number is strictly greater than {@code maxTick}.
     *
     * <p>Validates: Requirements 2.1, 2.4
     */
    @ParameterizedTest(name = "afterTick({0}) returns true for tick {1}")
    @MethodSource("aboveBoundCases")
    void afterTick_returnsTrue_whenTickExceedsMaxTick(long maxTick, long tickNumber) {
        // Validates: Requirements 2.1, 2.4
        StopCondition condition = StopCondition.afterTick(maxTick);

        assertTrue(condition.shouldStop(tick(tickNumber)),
                () -> "afterTick(" + maxTick + ") should return true for tick " + tickNumber);
    }
}
