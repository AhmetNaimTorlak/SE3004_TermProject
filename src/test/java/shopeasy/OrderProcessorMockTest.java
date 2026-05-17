package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Task 5 – Mocks &amp; Stubs (Chapter 6)
 *
 * <p>Target class: {@link OrderProcessor}
 *
 * <p>Use Mockito to mock {@link InventoryService} and {@link PaymentGateway},
 * then test {@link OrderProcessor#process(String, ShoppingCart)} in isolation.
 *
 * <h3>Required scenarios (at least 4)</h3>
 * <ol>
 *   <li><b>Happy path</b> — inventory available, payment succeeds → non-null {@link Order} returned.</li>
 *   <li><b>Inventory failure</b> — {@code isAvailable()} returns {@code false} for at least one item
 *       → method returns {@code null} AND {@code charge()} is <em>never</em> called.</li>
 *   <li><b>Payment failure</b> — inventory OK, {@code charge()} returns {@code false}
 *       → method returns {@code null}.</li>
 *   <li><b>Partial quantity</b> — define the expected behaviour when only some items
 *       pass the inventory check, and write a test for it.</li>
 * </ol>
 *
 * <h3>Verification</h3>
 * Use {@code verify(paymentGateway, never()).charge(...)} to assert that
 * payment is never attempted when inventory is insufficient.
 *
 * <h3>Reflection (add to your report)</h3>
 * Answer: What does mocking allow you to test that you could not test otherwise?
 * What does it prevent you from testing? When is mocking a bad idea?
 */
@ExtendWith(MockitoExtension.class)
class OrderProcessorMockTest {

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentGateway paymentGateway;

    @InjectMocks
    private OrderProcessor orderProcessor;

    private ShoppingCart cart;
    private Product widget;
    private Product headphones;

    @BeforeEach
    void setUp() {
        cart       = new ShoppingCart();
        widget     = new Product("P001", "Widget", 25.0, 100);
        headphones = new Product("P002", "Headphones", 40.0, 20);
    }

    /** Happy path: all items are available and payment succeeds, so a completed order is returned. */
    @Test
    void process_whenInventoryAndPaymentSucceed_returnsOrder() {
        cart.addItem(widget, 2);

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(paymentGateway.charge("customer-1", 50.0)).thenReturn(true);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNotNull();
        assertThat(order.getCustomerId()).isEqualTo("customer-1");
        assertThat(order.getTotal()).isEqualTo(50.0);
        assertThat(order.getItems()).hasSize(1);
        verify(inventoryService).isAvailable(widget, 2);
        verify(paymentGateway).charge("customer-1", 50.0);
    }

    /** Inventory failure: one unavailable item aborts the flow before any payment attempt. */
    @Test
    void process_whenInventoryFails_returnsNullAndNeverCharges() {
        cart.addItem(widget, 2);

        when(inventoryService.isAvailable(widget, 2)).thenReturn(false);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNull();
        verify(inventoryService).isAvailable(widget, 2);
        verify(paymentGateway, never()).charge(anyString(), anyDouble());
    }

    /** Payment failure: inventory passes, but a declined charge prevents order creation. */
    @Test
    void process_whenPaymentFails_returnsNull() {
        cart.addItem(widget, 2);

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(paymentGateway.charge("customer-1", 50.0)).thenReturn(false);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNull();
        verify(inventoryService).isAvailable(widget, 2);
        verify(paymentGateway).charge("customer-1", 50.0);
    }

    /**
     * Partial availability: checkout is all-or-nothing. If any cart line is unavailable,
     * processing stops immediately and no payment is attempted.
     */
    @Test
    void process_whenOnlySomeItemsAreAvailable_abortsWholeCheckout() {
        cart.addItem(widget, 2);
        cart.addItem(headphones, 1);

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(inventoryService.isAvailable(headphones, 1)).thenReturn(false);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNull();
        verify(inventoryService).isAvailable(widget, 2);
        verify(inventoryService).isAvailable(headphones, 1);
        verify(paymentGateway, never()).charge(anyString(), anyDouble());
    }

    /** Input validation: blank customer ids are rejected before dependencies are touched. */
    @Test
    void process_withBlankCustomerId_throwsBeforeUsingDependencies() {
        cart.addItem(widget, 1);

        assertThatThrownBy(() -> orderProcessor.process("   ", cart))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("customerId must not be null or blank");

        verifyNoInteractions(inventoryService, paymentGateway);
    }

    /** Input validation: null carts are rejected before dependencies are touched. */
    @Test
    void process_withNullCart_throwsBeforeUsingDependencies() {
        assertThatThrownBy(() -> orderProcessor.process("customer-1", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("cart must not be null");

        verifyNoInteractions(inventoryService, paymentGateway);
    }

    /** Input validation: empty carts are rejected before dependencies are touched. */
    @Test
    void process_withEmptyCart_throwsBeforeUsingDependencies() {
        assertThatThrownBy(() -> orderProcessor.process("customer-1", cart))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("cart must not be empty");

        verifyNoInteractions(inventoryService, paymentGateway);
    }

}
