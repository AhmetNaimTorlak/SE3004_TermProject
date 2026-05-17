package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 3 – Design by Contract (Chapter 4)
 *
 * <p>This task has two parts:
 *
 * <h3>Part A – Add contracts to production code</h3>
 * Open {@link ShoppingCart} and {@link PriceCalculator} and add {@code assert}
 * statements for the pre-conditions and post-conditions described in their Javadoc.
 * Note: assertions are enabled via {@code -ea} in Maven Surefire (already configured
 * in {@code pom.xml}).
 *
 * <p>Contracts to implement:
 * <ul>
 *   <li><b>ShoppingCart.addItem</b>: pre — {@code product != null}, {@code quantity > 0};
 *       post — {@code itemCount()} increased or product quantity updated.</li>
 *   <li><b>ShoppingCart.applyDiscount</b>: pre — {@code 0 <= discountRate <= 100};
 *       post — result &lt;= {@code total()} when {@code discountRate > 0}.</li>
 *   <li><b>PriceCalculator.calculate</b>: pre — {@code basePrice >= 0},
 *       {@code 0 <= discountRate <= 100}, {@code 0 <= taxRate <= 100};
 *       post — result {@code >= 0}.</li>
 *   <li><b>ShoppingCart invariant</b>: {@code total() >= 0} after any operation.</li>
 * </ul>
 *
 * <h3>Part B – Write contract tests</h3>
 * Write tests below that:
 * <ol>
 *   <li>Verify contracts hold for valid inputs (positive tests).</li>
 *   <li>Verify contracts are violated ({@code AssertionError}) for invalid inputs (negative tests).</li>
 * </ol>
 *
 * <p>Use {@code assertThatThrownBy(...).isInstanceOf(AssertionError.class)} to test violations.
 */
class ContractTest {

    private ShoppingCart cart;
    private PriceCalculator calculator;
    private Product product;

    @BeforeEach
    void setUp() {
        cart       = new ShoppingCart();
        calculator = new PriceCalculator();
        product    = new Product("P001", "Widget", 10.0, 50);
    }

    /** Positive contract test: valid addItem input satisfies its pre- and post-conditions. */
    @Test
    void addItem_withValidInput_holdsItsContract() {
        assertThatCode(() -> cart.addItem(product, 3)).doesNotThrowAnyException();
        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(3);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    /** Positive contract test: re-adding an existing product updates quantity without adding a line. */
    @Test
    void addItem_withExistingProduct_updatesQuantityAndPreservesInvariant() {
        cart.addItem(product, 2);

        assertThatCode(() -> cart.addItem(product, 3)).doesNotThrowAnyException();
        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    /** Negative contract test: addItem rejects a null product through its pre-condition. */
    @Test
    void addItem_withNullProduct_violatesPreCondition() {
        assertThatThrownBy(() -> cart.addItem(null, 1))
                .isInstanceOf(AssertionError.class);
    }

    /** Negative contract test: addItem rejects non-positive quantities through its pre-condition. */
    @Test
    void addItem_withNonPositiveQuantity_violatesPreCondition() {
        assertThatThrownBy(() -> cart.addItem(product, 0))
                .isInstanceOf(AssertionError.class);
    }

    /** Positive contract test: a valid positive discount lowers a positive total and keeps invariant intact. */
    @Test
    void applyDiscount_withValidRate_holdsItsContract() {
        cart.addItem(product, 2);

        double discounted = cart.applyDiscount(10.0);

        assertThat(discounted).isLessThanOrEqualTo(cart.total());
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    /** Negative contract test: applyDiscount rejects rates below the lower boundary. */
    @Test
    void applyDiscount_withNegativeRate_violatesPreCondition() {
        assertThatThrownBy(() -> cart.applyDiscount(-0.1))
                .isInstanceOf(AssertionError.class);
    }

    /** Negative contract test: applyDiscount rejects rates above the upper boundary. */
    @Test
    void applyDiscount_withRateAboveHundred_violatesPreCondition() {
        assertThatThrownBy(() -> cart.applyDiscount(100.1))
                .isInstanceOf(AssertionError.class);
    }

    /** Positive contract test: valid calculate input produces a non-negative result. */
    @Test
    void calculate_withValidInput_holdsItsContract() {
        double result = calculator.calculate(100.0, 10.0, 20.0);

        assertThat(result).isEqualTo(108.0);
        assertThat(result).isGreaterThanOrEqualTo(0.0);
    }

    /** Negative contract test: calculate rejects a negative base price. */
    @Test
    void calculate_withNegativeBasePrice_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(-0.01, 10.0, 20.0))
                .isInstanceOf(AssertionError.class);
    }

    /** Negative contract test: calculate rejects discount rates outside [0, 100]. */
    @Test
    void calculate_withInvalidDiscountRate_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100.0, 100.1, 20.0))
                .isInstanceOf(AssertionError.class);
    }

    /** Negative contract test: calculate rejects tax rates outside [0, 100]. */
    @Test
    void calculate_withInvalidTaxRate_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100.0, 10.0, -0.1))
                .isInstanceOf(AssertionError.class);
    }

    /** Invariant test: cart mutations keep the raw total non-negative after every operation. */
    @Test
    void cartMutations_preserveNonNegativeTotalInvariant() {
        cart.addItem(product, 2);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);

        cart.updateQuantity("P001", 4);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);

        cart.removeItem("P001");
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);

        cart.addItem(product, 1);
        cart.clear();
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

}
