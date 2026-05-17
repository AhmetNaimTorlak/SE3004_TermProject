package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 1 – Specification-Based Testing (Chapter 2)
 *
 * <p>Target class: {@link PriceCalculator}
 *
 * <p>Your goal is to test {@code PriceCalculator.calculate(basePrice, discountRate, taxRate)}
 * using the domain testing technique from Chapter 2:
 * <ol>
 *   <li>Identify equivalence partitions for each input dimension.</li>
 *   <li>Identify boundary values between partitions (on-point / off-point).</li>
 *   <li>Write at least 10 meaningful test cases that cover both partitions and boundaries.</li>
 *   <li>Use {@code @ParameterizedTest} with {@code @CsvSource} for tests that share structure.</li>
 *   <li>Add a comment above each test method explaining which partition or boundary it covers.</li>
 * </ol>
 *
 * <h3>Input dimensions to consider</h3>
 * <ul>
 *   <li><b>basePrice</b>  – zero, positive, very large</li>
 *   <li><b>discountRate</b> – 0 (no discount), (0,100) typical, 100 (full discount)</li>
 *   <li><b>taxRate</b>    – 0 (no tax), (0,100) typical, 100 (100% tax)</li>
 * </ul>
 */
class PriceCalculatorSpecTest {

    private PriceCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new PriceCalculator();
    }

    /** Partition: zero base price — every valid discount/tax combination must still return zero. */
    @ParameterizedTest(name = "zero base, disc={0}%, tax={1}% => 0")
    @CsvSource({
            "0.0,   0.0",
            "25.0, 18.0",
            "100.0, 100.0"
    })
    void zeroBasePriceAlwaysReturnsZero(double discountRate, double taxRate) {
        assertThat(calculator.calculate(0.0, discountRate, taxRate)).isEqualTo(0.0);
    }

    /** Boundary/off-point for basePrice: the smallest practical positive value stays in the positive partition. */
    @Test
    void tinyPositiveBasePriceIsCalculatedCorrectly() {
        double result = calculator.calculate(0.01, 10.0, 20.0);

        assertThat(result).isCloseTo(0.0108, within(0.000001));
    }

    /** Partition: very large positive base price — large values should still follow the same formula. */
    @Test
    void veryLargeBasePriceIsCalculatedCorrectly() {
        double result = calculator.calculate(1_000_000.0, 15.0, 8.0);

        assertThat(result).isCloseTo(918_000.0, within(0.001));
    }

    /** Boundary: discountRate at lower bound (0%) — no reduction is applied before tax. */
    @Test
    void zeroDiscountLeavesBasePriceUntouchedBeforeTax() {
        double result = calculator.calculate(100.0, 0.0, 20.0);

        assertThat(result).isCloseTo(120.0, within(0.001));
    }

    /** Off-points: discountRate just inside both valid boundaries still uses the regular formula. */
    @ParameterizedTest(name = "disc={0}% => final={1}")
    @CsvSource({
            "1.0,  106.92",
            "99.0,   1.08"
    })
    void discountRatesJustInsideTheBoundariesAreCalculatedCorrectly(
            double discountRate,
            double expected) {
        double result = calculator.calculate(100.0, discountRate, 8.0);

        assertThat(result).isCloseTo(expected, within(0.001));
    }

    /** Boundary: discountRate at upper bound (100%) — a full discount wipes the price to zero. */
    @Test
    void hundredPercentDiscountReturnsZeroEvenWhenTaxExists() {
        double result = calculator.calculate(100.0, 100.0, 20.0);

        assertThat(result).isEqualTo(0.0);
    }

    /** Boundary: taxRate at lower bound (0%) — no tax is added after the discount. */
    @Test
    void zeroTaxLeavesDiscountedPriceUntouched() {
        double result = calculator.calculate(100.0, 25.0, 0.0);

        assertThat(result).isCloseTo(75.0, within(0.001));
    }

    /** Off-points: taxRate just inside both valid boundaries still uses the regular formula. */
    @ParameterizedTest(name = "tax={0}% => final={1}")
    @CsvSource({
            "1.0,  75.75",
            "99.0, 149.25"
    })
    void taxRatesJustInsideTheBoundariesAreCalculatedCorrectly(
            double taxRate,
            double expected) {
        double result = calculator.calculate(100.0, 25.0, taxRate);

        assertThat(result).isCloseTo(expected, within(0.001));
    }

    /** Boundary: taxRate at upper bound (100%) — the discounted subtotal is doubled. */
    @Test
    void hundredPercentTaxDoublesTheDiscountedSubtotal() {
        double result = calculator.calculate(100.0, 25.0, 100.0);

        assertThat(result).isCloseTo(150.0, within(0.001));
    }

    /** Partition: ordinary in-range combinations — verify the full discount-then-tax formula. */
    @ParameterizedTest(name = "base={0}, disc={1}%, tax={2}% => {3}")
    @CsvSource({
            "100.0, 10.0, 20.0, 108.0",
            "200.0,  5.0, 10.0, 209.0",
            " 80.0, 12.5,  8.0,  75.6",
            " 49.99, 30.0, 18.0, 41.29174"
    })
    void typicalValidCombinationsFollowTheSpecification(
            double basePrice,
            double discountRate,
            double taxRate,
            double expected) {
        double result = calculator.calculate(basePrice, discountRate, taxRate);

        assertThat(result).isCloseTo(expected, within(0.001));
    }

    /** Invalid partitions: values outside the specified domain violate the calculator contract. */
    @ParameterizedTest(name = "base={0}, disc={1}%, tax={2}% is invalid")
    @CsvSource({
            "-0.01,  10.0,  20.0",
            "100.0, -0.01,  20.0",
            "100.0, 100.1,  20.0",
            "100.0,  10.0, -0.01",
            "100.0,  10.0, 100.1"
    })
    void invalidInputsViolateTheSpecifiedDomain(
            double basePrice,
            double discountRate,
            double taxRate) {
        assertThatThrownBy(() -> calculator.calculate(basePrice, discountRate, taxRate))
                .isInstanceOf(AssertionError.class);
    }

}
