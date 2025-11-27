import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.List;

public class CartItemRepository extends BaseRepository<CartItem> {

    public CartItemRepository() {
        super("cart-items.csv");
    }

    
    protected String entityToLine(CartItem entity) {
        return entity.getId() + "," + 
               entity.getCartId() + "," + 
               entity.getProductId() + "," + 
               entity.getQuantity() + "," + 
               entity.getPrice();
    }

    
    protected CartItem lineToEntity(String line) {
        String[] parts = line.split(",");
        if (parts.length < 5) return null;
        
        Long id = Long.parseLong(parts[0].trim());
        Long cartId = Long.parseLong(parts[1].trim());
        Long productId = Long.parseLong(parts[2].trim());
        Integer quantity = Integer.parseInt(parts[3].trim());
        long price = Long.parseLong(parts[4].trim());
        
        return new CartItem(id, cartId, productId, quantity, price);
    }

    
    protected Long getId(CartItem entity) {
        return entity.getId();
    }

    
    protected void setId(CartItem entity, Long id) {
        entity.setId(id);
    }

    public List<CartItem> findByCartId(Long cartId) {
        return cache.stream()
                .filter(item -> item.getCartId().equals(cartId))
                .collect(Collectors.toList());
    }
}
