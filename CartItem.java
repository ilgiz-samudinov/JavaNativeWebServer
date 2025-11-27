public class CartItem {

    private Long id;
    private Long cartId;
    private Long productId;
    private Integer quantity;
    private long price;

    public CartItem() {}

    public CartItem(Long id, Long cartId, Long productId, Integer quantity, long price) {
        this.id = id;
        this.cartId = cartId;
        this.productId = productId;
        this.quantity = quantity;
        this.price = price;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCartId() { return cartId; }
    public void setCartId(Long cartId) { this.cartId = cartId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }


    public String toString() {
        return id + "," + cartId + "," + productId + "," + quantity + "," + price;
    }


    public long getTotalPrice() {
        return this.price * this.quantity;
    }

}
