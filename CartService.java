import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

public class CartService {
    public final CartRepository cartRepository;
    public final HttpUtil httpUtil;
    private final UserService userService;
    private final CartItemRepository cartItemRepository;
    private final ProductService productService;


    public CartService(CartRepository cartRepository,
                       HttpUtil httpUtil,
                       UserService userService,
                       CartItemRepository cartItemRepository,
                       ProductService productService) {
        this.cartRepository = cartRepository;
        this.httpUtil = httpUtil;
        this.userService = userService;
        this.cartItemRepository = cartItemRepository;
        this.productService = productService;
    }


    public void createCart(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                           Map<String, String> headers) {
        try {
            int contentLength = headers.containsKey("Content-Length") ?
                                Integer.parseInt(headers.get("Content-Length")) : 0;
            Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

            String userId = params.get("userId");
            User user = userService.getUserById(Long.parseLong(userId));

            Cart cart = new Cart(null, Long.parseLong(userId));
            cartRepository.save(cart);
            httpUtil.redirect(writer, dataOut, "/api/carts");
        } catch (Exception e) {
            System.err.println("Ошибка при создании корзины: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public void deleteCart(long id, PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            boolean ok = cartRepository.deleteById(id);
            if (!ok) {
                httpUtil.sendResponse(writer, dataOut, "Cart not found", "text/html", 404);
                return;
            }

            httpUtil.redirect(writer, dataOut, "/api/carts");
        } catch (Exception e) {
            System.err.println("Ошибка при удалении cart: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }


    public Cart getCartById(Long userId) {
        Cart cart = cartRepository.findById(userId).orElse(null);

        if (cart != null) {
            List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
            cart.setCartItems(items);
        }

        return cart;
    }

    public Cart getCartById(Long id, PrintWriter writer, BufferedOutputStream dataOut) throws IOException {
        return cartRepository.findById(id).orElseGet(() -> {
            try {
                httpUtil.sendResponse(writer, dataOut, "Cart not found", "text/html", 404);
            } catch (IOException e) {
                e.printStackTrace();
            }
            return null;
        });
    }


    public Cart getOrCreateCartByUserId(Long userId) {
        Cart cart = cartRepository.findAll().stream()
                    .filter(c -> c.getUserId().equals(userId))
                    .findFirst()
                    .orElse(null);

        if (cart == null) {
            cart = new Cart(null, userId);
            cartRepository.save(cart);
        }

        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        cart.setCartItems(items);

        return cart;
    }


    public List<CartItem> getCartItemsByUserId(Long userId) {
        List<Cart> userCarts = cartRepository.findAll().stream()
                               .filter(c -> c.getUserId().equals(userId))
                               .toList();

        List<Long> cartIds = userCarts.stream()
                             .map(Cart::getId)
                             .toList();

        return cartItemRepository.findAll().stream()
               .filter(item -> cartIds.contains(item.getCartId()))
               .toList();
    }



    public void viewUserCartItemsPage(PrintWriter writer, BufferedOutputStream dataOut, long userId) {
        try {
            List<CartItem> userCartItems = getCartItemsByUserId(userId);
            String templateHtml = new String(Files.readAllBytes(Paths.get("html/carts.html")), StandardCharsets.UTF_8);
            String cartItemsHtml;
            long cartTotalPrice = 0L;

            if (userCartItems.isEmpty()) {
                cartItemsHtml = "<p class=\"empty\">У пользователя нет товаров в корзине.</p>";
            } else {
                StringBuilder cartItemsBuilder = new StringBuilder();
                cartItemsBuilder.append("<table class=\"cart-table\">")
                .append("<thead><tr>")
                .append("<th>ID</th>")
                .append("<th>Название товара</th>")
                .append("<th>Цена</th>")
                .append("<th>Количество</th>")
                .append("<th>Сумма</th>")
                .append("<th>Действия</th>")
                .append("</tr></thead><tbody>");

                for (CartItem cartItem : userCartItems) {
                    long lineItemTotalPrice = (long) cartItem.getQuantity() * cartItem.getPrice();
                    cartTotalPrice += lineItemTotalPrice;
                    Product product = productService.getProductById(cartItem.getProductId());
                    String productTitle = product != null ? product.getTitle() : "Товар удалён";

                    cartItemsBuilder.append("<tr>")
                    .append("<td>").append(cartItem.getId()).append("</td>")
                    .append("<td>").append(productTitle).append("</td>")
                    .append("<td>").append(cartItem.getPrice()).append("</td>")
                    .append("<td>")
                    .append("<form method=\"POST\" action=\"/api/cart-items/update\" style=\"display:inline-block; margin:0;\">")
                    .append("<input type=\"number\" name=\"quantity_").append(cartItem.getId())
                    .append("\" value=\"").append(cartItem.getQuantity()).append("\" min=\"1\" class=\"quantity-input\">")
                    .append("<input type=\"hidden\" name=\"updateId\" value=\"").append(cartItem.getId()).append("\">")
                    .append("</td>")
                    .append("<td>").append(lineItemTotalPrice).append("</td>")
                    .append("<td class=\"actions-cell\">")
                    .append("<button type=\"submit\" class=\"update-btn\">Обновить</button>")
                    .append("</form>")
                    .append("<a href=\"/api/cart-items/delete?id=").append(cartItem.getId())
                    .append("\" class=\"delete-link\">Удалить</a>")
                    .append("</td>")
                    .append("</tr>");
                }

                cartItemsBuilder.append("</tbody></table>");
                cartItemsHtml = cartItemsBuilder.toString();
            }

            String finalHtml = templateHtml
                               .replace("{{userId}}", String.valueOf(userId))
                               .replace("{{items_table}}", cartItemsHtml)
                               .replace("{{total}}", String.valueOf(cartTotalPrice));

            httpUtil.sendResponse(writer, dataOut, finalHtml, "text/html", 200);

        } catch (IOException ioException) {
            System.err.println("Ошибка при отображении элементов корзины пользователя: " + ioException.getMessage());
            ioException.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException innerException) {
                innerException.printStackTrace();
            }
        }
    }

}
