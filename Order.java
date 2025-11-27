import java.util.ArrayList;
import java.util.List;

public class Order {
    private Long id;
    private Long userId;
    private OrderStatus orderStatus;
    private long totalPrice;
    private List<OrderItem> items;

    public Order(Long id, Long userId) {
        this.id = id;
        this.userId = userId;
        this.orderStatus = OrderStatus.NEW;
        this.totalPrice = 0;
        this.items = new ArrayList<>();
    }


    public static Order fromCart(Long orderId, Cart cart) {
        Order order = new Order(orderId, cart.getUserId());
        for (CartItem cartItem : cart.getCartItems()) {
            OrderItem orderItem = new OrderItem(
                null,
                orderId,                       
                cartItem.getProductId(),
                cartItem.getQuantity(),
                cartItem.getPrice()
            );
            order.addItem(orderItem);
        }
        return order;
    }



    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(OrderStatus orderStatus) {
        this.orderStatus = orderStatus;
    }

    public long getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(long totalPrice) {
        this.totalPrice = totalPrice;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    public void addItem(OrderItem item) {
        this.items.add(item);
        calculateTotalPrice();
    }

    public void removeItem(OrderItem item) {
        this.items.remove(item);
        calculateTotalPrice();
    }

    private void calculateTotalPrice() {
        this.totalPrice = items.stream()
                          .mapToLong(item -> item.getPrice() * item.getQuantity())
                          .sum();
    }


    public String toString() {
        return "Order{" +
               "id=" + id +
               ", userId=" + userId +
               ", orderStatus=" + orderStatus +
               ", totalPrice=" + totalPrice +
               '}';
    }
}