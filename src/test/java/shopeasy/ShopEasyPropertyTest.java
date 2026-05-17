package shopeasy;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 4 – Property-Based Testing (Chapter 5)
 *
 * <p>Target classes: {@link PriceCalculator}, {@link ShoppingCart}
 *
 * <p>Using jqwik, define and test at least <strong>3 distinct properties</strong>.
 * You must use at least one custom {@code @Provide} method.
 *
 * <h3>Suggested properties (you may use these or design your own)</h3>
 * <ul>
 *   <li><b>Monotonicity</b> – For any fixed base and tax, increasing the discount
 *       rate never increases the final price.</li>
 *   <li><b>Identity</b> – A 0% discount and 0% tax returns exactly the base price.</li>
 *   <li><b>Boundedness</b> – The result is always &gt;= 0.</li>
 *   <li><b>Cart commutativity</b> – Adding product A then B yields the same total
 *       as adding B then A.</li>
 *   <li><b>Discount transitivity</b> – Applying a 10% then another 10% discount via
 *       {@code applyDiscount} is equivalent to a single call with the compounded rate
 *       (think carefully: is this actually true for this implementation?).</li>
 * </ul>
 *
 * <h3>For each property, include a comment that answers:</h3>
 * <ol>
 *   <li>What does this property mean in plain English?</li>
 *   <li>What class of bugs would this property catch?</li>
 * </ol>
 *
 * <h3>If jqwik finds a failing case</h3>
 * Do not just fix the test. Investigate the root cause and explain it in your
 * reflection report (include the counterexample jqwik printed).
 */
class ShopEasyPropertyTest {

    /**
     * Property: valid pricing inputs never produce a negative final price.
     * Plain English: discounts may reduce a price, but a valid checkout price must not drop below zero.
     * Bug class caught: sign mistakes, over-discounting, or arithmetic paths that create impossible totals.
     */
    @Property
    void finalPriceIsNeverNegative(
            @ForAll @DoubleRange(min = 0.0, max = 10_000.0) double base,
            @ForAll @DoubleRange(min = 0.0, max = 100.0) double discount,
            @ForAll @DoubleRange(min = 0.0, max = 100.0) double tax) {
        PriceCalculator calculator = new PriceCalculator();

        double result = calculator.calculate(base, discount, tax);

        assertThat(result).isGreaterThanOrEqualTo(0.0);
    }

    /**
     * Property: 0% discount and 0% tax are the identity transformation.
     * Plain English: if nothing changes the price, the final amount must equal the original amount.
     * Bug class caught: accidental fees, rounding drift, or a broken baseline formula.
     */
    @Property
    void zeroDiscountAndZeroTaxReturnTheBasePrice(
            @ForAll @DoubleRange(min = 0.0, max = 10_000.0) double base) {
        PriceCalculator calculator = new PriceCalculator();

        double result = calculator.calculate(base, 0.0, 0.0);

        assertThat(result).isEqualTo(base);
    }

    /**
     * Property: for a fixed base and tax, increasing the discount never increases the final price.
     * Plain English: a larger discount must be at least as good for the customer as a smaller one.
     * Bug class caught: reversed discount signs or applying discounts as surcharges.
     */
    @Property
    void increasingDiscountNeverIncreasesTheFinalPrice(
            @ForAll @DoubleRange(min = 0.0, max = 10_000.0) double base,
            @ForAll @DoubleRange(min = 0.0, max = 100.0) double firstDiscount,
            @ForAll @DoubleRange(min = 0.0, max = 100.0) double secondDiscount,
            @ForAll @DoubleRange(min = 0.0, max = 100.0) double tax) {
        PriceCalculator calculator = new PriceCalculator();
        double lowerDiscount = Math.min(firstDiscount, secondDiscount);
        double higherDiscount = Math.max(firstDiscount, secondDiscount);

        double lowerDiscountPrice = calculator.calculate(base, lowerDiscount, tax);
        double higherDiscountPrice = calculator.calculate(base, higherDiscount, tax);

        assertThat(higherDiscountPrice).isLessThanOrEqualTo(lowerDiscountPrice);
    }

    /**
     * Property: adding two distinct products in either order produces the same cart total.
     * Plain English: the cart total depends on what is inside the cart, not the order items were added.
     * Bug class caught: order-dependent accumulation, mistaken overwrites, or state leaks while adding items.
     */
    @Property
    void addingDistinctProductsInEitherOrderProducesTheSameTotal(
            @ForAll("distinctProductPairs") ProductPair products,
            @ForAll @IntRange(min = 1, max = 20) int firstQuantity,
            @ForAll @IntRange(min = 1, max = 20) int secondQuantity) {
        ShoppingCart firstOrder = new ShoppingCart();
        firstOrder.addItem(products.first(), firstQuantity);
        firstOrder.addItem(products.second(), secondQuantity);

        ShoppingCart secondOrder = new ShoppingCart();
        secondOrder.addItem(products.second(), secondQuantity);
        secondOrder.addItem(products.first(), firstQuantity);

        assertThat(firstOrder.total()).isCloseTo(secondOrder.total(), within(0.000001));
    }

    /** Custom provider: valid products with stable, distinct ids for cart-order properties. */
    @Provide
    Arbitrary<ProductPair> distinctProductPairs() {
        Arbitrary<Integer> suffixes = Arbitraries.integers()
                .between(1, 1_000);
        Arbitrary<Double> prices = Arbitraries.doubles()
                .between(0.01, 500.0);

        return Combinators.combine(suffixes, suffixes, prices, prices)
                .filter((firstSuffix, secondSuffix, firstPrice, secondPrice) ->
                        !firstSuffix.equals(secondSuffix))
                .as((firstSuffix, secondSuffix, firstPrice, secondPrice) ->
                        new ProductPair(
                                new Product("P-" + firstSuffix, "Product-" + firstSuffix, firstPrice, 100),
                                new Product("P-" + secondSuffix, "Product-" + secondSuffix, secondPrice, 100)
                        ));
    }

    /** Small helper value object for a generated pair of distinct products. */
    private record ProductPair(Product first, Product second) {
    }

}
