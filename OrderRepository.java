import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class OrderRepository extends BaseRepository<Order> {

    public OrderRepository() {
        super("orders.csv");
    }

    protected String entityToLine(Order order) {
        return order.getId() + "," +
               order.getUserId() + "," +
               order.getOrderStatus().name() + "," +
               order.getTotalPrice();
    }

    
    protected Order lineToEntity(String line) {
        if (line == null) return null;
        line = line.trim();
        if (line.isEmpty()) return null;

        String[] parts = line.split(",", 4);
        if (parts.length < 4) {
            System.err.println("Invalid line (wrong number of fields): " + line);
            return null;
        }

        try {
            Long id = Long.parseLong(parts[0].trim());
            Long userId = Long.parseLong(parts[1].trim());
            OrderStatus status = OrderStatus.valueOf(parts[2].trim());
            long totalPrice = Long.parseLong(parts[3].trim());

            Order order = new Order(id, userId);
            order.setOrderStatus(status);
            order.setTotalPrice(totalPrice);
            return order;
        } catch (IllegalArgumentException e) {
            System.err.println("Parse error for line: " + line + " -> " + e.getMessage());
            return null;
        }
    }

    
    protected Long getId(Order entity) {
        return entity.getId();
    }

    
    protected void setId(Order entity, Long id) {
        entity.setId(id);
    }
}
