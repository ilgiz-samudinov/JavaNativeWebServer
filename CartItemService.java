import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.NoSuchElementException;

public class CartItemService {
    private final HttpUtil httpUtil;
    private final CartItemRepository cartItemRepository;
    private final CartService cartService;
    private final ProductService productService;
    private final SessionManager sessionManager;



    public CartItemService(HttpUtil httpUtil,
                           CartItemRepository cartItemRepository,
                           CartService cartService,
                           ProductService productService,
                           SessionManager sessionManager) {
        this.httpUtil = httpUtil;
        this.cartItemRepository = cartItemRepository;
        this.cartService = cartService;
        this.productService = productService;
        this.sessionManager = sessionManager;
    }

    public void createCartItem(BufferedReader reader, PrintWriter writer,
                               BufferedOutputStream dataOut, Map<String, String> headers) {
        try {
            int contentLength = 0;
            if (headers.containsKey("Content-Length")) {
                contentLength = Integer.parseInt(headers.get("Content-Length"));
            }

            Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);
            Long productId = Long.parseLong(params.get("productId"));


            Integer quantity;

            if (params.containsKey("quantity") && params.get("quantity") != null && !params.get("quantity").isEmpty()) {
                quantity = Integer.parseInt(params.get("quantity"));
            } else {
                quantity = 1;
            }


            String cookieHeader = headers.get("Cookie");
            String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
            Long userId = sessionManager.getUserIdBySession(sessionId);

            if (userId == null) {
                httpUtil.redirect(writer, dataOut, "/login");
                return;
            }

            Cart cart = cartService.getOrCreateCartByUserId(userId);
            Product product = productService.getProductById(productId);

            CartItem cartItem = new CartItem(null, cart.getId(), productId, quantity, product.getPrice());
            cartItemRepository.save(cartItem);
            cart.addItem(cartItem);

            httpUtil.redirect(writer, dataOut, "/api/carts");
        } catch (Exception e) {
            System.err.println("Ошибка при создании CartItem: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



    public void updateCartItem(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                               Map<String, String> headers) {
        try {
            int contentLength = headers.containsKey("Content-Length") ?
                                Integer.parseInt(headers.get("Content-Length")) : 0;
            Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

            String updateIdStr = params.get("updateId");
            if (updateIdStr != null) {
                long cartItemId = Long.parseLong(updateIdStr);
                int quantity = Integer.parseInt(params.get("quantity_" + cartItemId));
                CartItem item = cartItemRepository.findById(cartItemId)
                                .orElseThrow(() -> new NoSuchElementException("CartItem not found"));
                item.setQuantity(quantity);
                cartItemRepository.save(item);
                httpUtil.redirect(writer, dataOut, "/api/carts");
            }
        } catch (Exception e) {
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ignored) {}
        }
    }


    public void deleteCartItem(long id, PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            boolean ok = cartItemRepository.deleteById(id);
            if (!ok) {
                httpUtil.sendResponse(writer, dataOut, "CartItem not found", "text/html", 404);
                return;
            }
            httpUtil.redirect(writer, dataOut, "/api/carts");
        } catch (Exception e) {
            System.err.println("Ошибка при удалении CartItem: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }






    public CartItem getCartItemById(Long id) {
        return cartItemRepository.findById(id)
               .orElseThrow(() -> new NoSuchElementException("CartItem with id " + id + " not found"));
    }

    public void editCartItemPage(PrintWriter writer, BufferedOutputStream dataOut, long id) {
        try {
            CartItem item = getCartItemById(id);
            if (item == null) {
                httpUtil.sendResponse(writer, dataOut, "CartItem not found", "text/html", 404);
                return;
            }

            String html = new String(Files.readAllBytes(Paths.get("html/edit-cart-item.html")), StandardCharsets.UTF_8);
            html = html.replace("{{id}}", String.valueOf(item.getId()))
                   .replace("{{productId}}", String.valueOf(item.getProductId()))
                   .replace("{{quantity}}", String.valueOf(item.getQuantity()))
                   .replace("{{price}}", String.valueOf(item.getPrice()));

            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке страницы редактирования CartItem: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



    public void findAllCartItemsPage(PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            String template = new String(Files.readAllBytes(Paths.get("html/cart-items.html")), StandardCharsets.UTF_8);
            StringBuilder list = new StringBuilder();

            for (CartItem item : cartItemRepository.findAll()) {
                list.append("<li>")
                .append("ID: ").append(item.getId())
                .append(", ProductId: ").append(item.getProductId())
                .append(", CartId: ").append(item.getCartId())
                .append(", Quantity: ").append(item.getQuantity())
                .append(", Price: ").append(item.getPrice())
                .append("</li>");
            }

            String html = template.replace("{{cart-items}}", list.toString());
            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке страницы корзины: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }
}
