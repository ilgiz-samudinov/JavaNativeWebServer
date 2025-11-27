import java.util.List;
import java.util.stream.Collectors;

public class OrderItemRepository extends BaseRepository<OrderItem> {

    public OrderItemRepository() {
        super("order-items.csv"); 
    }

    protected String entityToLine(OrderItem entity) {
        return entity.getId() + "," +
               entity.getOrderId() + "," +
               entity.getProductId() + "," +
               entity.getQuantity() + "," +
               entity.getPrice();
    }

    protected OrderItem lineToEntity(String line) {
        String[] parts = line.split(",");
        if (parts.length < 5) return null;

        Long id = Long.parseLong(parts[0].trim());
        Long orderId = Long.parseLong(parts[1].trim());
        Long productId = Long.parseLong(parts[2].trim());
        Integer quantity = Integer.parseInt(parts[3].trim());
        long price = Long.parseLong(parts[4].trim());

        return new OrderItem(id, orderId, productId, quantity, price);
    }

    protected Long getId(OrderItem entity) {
        return entity.getId();
    }

    protected void setId(OrderItem entity, Long id) {
        entity.setId(id);
    }


    public List<OrderItem> findByOrderId(Long orderId) {
        return cache.stream()
               .filter(item -> item.getOrderId().equals(orderId))
               .collect(Collectors.toList());
    }
}
