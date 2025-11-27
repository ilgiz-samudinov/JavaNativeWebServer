import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

public class CartRepository extends BaseRepository<Cart> {

    public CartRepository() {
        super("carts.csv");
    }

    
    protected String entityToLine(Cart entity) {
        return entity.getId() + "," + (entity.getUserId() != null ? entity.getUserId() : "null");
    }

    
    protected Cart lineToEntity(String line) {
        if (line == null || line.trim().isEmpty()) return null;

        String[] parts = line.split(",");
        if (parts.length < 2) return null;

        Long id = parseLongOrNull(parts[0].trim());
        Long userId = parseLongOrNull(parts[1].trim());

        return new Cart(id, userId);
    }

    
    protected Long getId(Cart entity) {
        return entity.getId();
    }

    
    protected void setId(Cart entity, Long id) {
        entity.setId(id);
    }

    
    private Long parseLongOrNull(String s) {
        if (s == null || s.isEmpty() || s.equalsIgnoreCase("null")) return null;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            System.err.println("Ошибка при парсинге числа: \"" + s + "\"");
            e.printStackTrace();
            return null;
        }
    }
}
