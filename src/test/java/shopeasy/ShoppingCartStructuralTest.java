package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 2 – Structural Testing &amp; Code Coverage (Chapter 3)
 *
 * <p>Target class: {@link ShoppingCart}
 *
 * <h3>Workflow</h3>
 * <ol>
 *   <li>Write an initial test suite based on the specification (Javadoc of ShoppingCart).</li>
 *   <li>Run {@code mvn test} to generate the JaCoCo report:
 *       <pre>  target/site/jacoco/index.html</pre></li>
 *   <li>Open the report, navigate to {@code ShoppingCart}, and identify uncovered branches.</li>
 *   <li>Add tests specifically to cover those branches until branch coverage &gt;= 80%.</li>
 *   <li>Take a screenshot of the final JaCoCo summary and put it in {@code report/jacoco-screenshot.png}.</li>
 * </ol>
 *
 * <h3>Branches to think about</h3>
 * <ul>
 *   <li>{@code addItem}: product already in cart vs. new product</li>
 *   <li>{@code removeItem}: product found vs. not found in cart</li>
 *   <li>{@code updateQuantity}: product found vs. not found, quantity valid vs. invalid</li>
 *   <li>{@code applyDiscount}: zero discount, positive discount</li>
 *   <li>{@code total}: empty cart vs. non-empty cart</li>
 * </ul>
 *
 * <h3>Bonus (PIT Mutation Testing)</h3>
 * Run: {@code mvn org.pitest:pitest-maven:mutationCoverage}
 * <br>Examine the HTML report in {@code target/pit-reports/}. Find two surviving mutants,
 * explain why each survived, and describe a test that would kill it. Add this analysis
 * to your reflection report.
 */
class ShoppingCartStructuralTest {

    private ShoppingCart cart;
    private Product apple;
    private Product banana;

    @BeforeEach
    void setUp() {
        cart   = new ShoppingCart();
        apple  = new Product("P001", "Apple",  1.50, 100);
        banana = new Product("P002", "Banana", 0.80, 50);
    }

    /** Happy path / empty-loop branch: a new cart starts with no lines and a zero total. */
    @Test
    void newCartStartsEmpty() {
        assertThat(cart.itemCount()).isZero();
        assertThat(cart.total()).isEqualTo(0.0);
    }

    /** Branch: addItem when the product is not already present — create a new cart line. */
    @Test
    void addItem_withNewProduct_createsANewLine() {
        cart.addItem(apple, 2);

        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.getItems()).hasSize(1);
        assertThat(cart.getItems().get(0).getProduct()).isEqualTo(apple);
        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(cart.total()).isCloseTo(3.00, within(0.001));
    }

    /** Branch: addItem when the product already exists — merge quantities instead of adding a line. */
    @Test
    void addItem_withExistingProduct_combinesQuantities() {
        cart.addItem(apple, 2);
        cart.addItem(apple, 3);

        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(cart.total()).isCloseTo(7.50, within(0.001));
    }

    /** Branches: total over a non-empty cart and addItem with multiple distinct products. */
    @Test
    void total_withMultipleProducts_sumsAllSubtotals() {
        cart.addItem(apple, 2);
        cart.addItem(banana, 3);

        assertThat(cart.itemCount()).isEqualTo(2);
        assertThat(cart.total()).isCloseTo(5.40, within(0.001));
    }

    /** Branch: removeItem when the product exists — the matching line is removed. */
    @Test
    void removeItem_whenProductExists_removesOnlyThatProduct() {
        cart.addItem(apple, 2);
        cart.addItem(banana, 3);

        cart.removeItem("P001");

        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.getItems().get(0).getProduct()).isEqualTo(banana);
        assertThat(cart.total()).isCloseTo(2.40, within(0.001));
    }

    /** Branch: removeItem when the product is absent — the cart remains unchanged. */
    @Test
    void removeItem_whenProductIsMissing_doesNothing() {
        cart.addItem(apple, 2);

        cart.removeItem("P999");

        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.total()).isCloseTo(3.00, within(0.001));
    }

    /** Branches: updateQuantity with a valid amount and a matching product id. */
    @Test
    void updateQuantity_whenProductExists_changesTheStoredQuantity() {
        cart.addItem(apple, 2);

        cart.updateQuantity("P001", 4);

        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(4);
        assertThat(cart.total()).isCloseTo(6.00, within(0.001));
    }

    /** Branch: updateQuantity rejects quantities at or below zero before scanning cart lines. */
    @Test
    void updateQuantity_withNonPositiveQuantity_throws() {
        cart.addItem(apple, 2);

        assertThatThrownBy(() -> cart.updateQuantity("P001", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be > 0");
    }

    /** Branch: updateQuantity with a valid quantity but no matching product id — throw not-found error. */
    @Test
    void updateQuantity_whenProductIsMissing_throws() {
        cart.addItem(apple, 2);

        assertThatThrownBy(() -> cart.updateQuantity("P999", 4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product not found in cart: P999");
    }

    /** Partition: zero discount — applyDiscount returns the raw total unchanged. */
    @Test
    void applyDiscount_withZeroRate_returnsTheRawTotal() {
        cart.addItem(apple, 2);

        assertThat(cart.applyDiscount(0.0)).isCloseTo(3.00, within(0.001));
        assertThat(cart.total()).isCloseTo(3.00, within(0.001));
    }

    /** Partition: positive discount — applyDiscount returns a lower value without mutating the cart total. */
    @Test
    void applyDiscount_withPositiveRate_returnsDiscountedTotalWithoutPersistingIt() {
        cart.addItem(apple, 2);

        assertThat(cart.applyDiscount(10.0)).isCloseTo(2.70, within(0.001));
        assertThat(cart.total()).isCloseTo(3.00, within(0.001));
    }

    /** Specification coverage: the returned item view cannot be modified by callers. */
    @Test
    void getItems_returnsAnUnmodifiableView() {
        cart.addItem(apple, 1);

        assertThatThrownBy(() -> cart.getItems().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /** Specification coverage: clear removes every cart line and restores the empty-cart state. */
    @Test
    void clear_removesAllItems() {
        cart.addItem(apple, 2);
        cart.addItem(banana, 3);

        cart.clear();

        assertThat(cart.itemCount()).isZero();
        assertThat(cart.total()).isEqualTo(0.0);
    }

    /** Specification coverage: toString reports the current item count and total for diagnostics. */
    @Test
    void toString_reflectsTheCurrentCartState() {
        cart.addItem(apple, 2);

        assertThat(cart.toString()).matches("ShoppingCart\\{items=1, total=3[.,]00\\}");
    }

}
