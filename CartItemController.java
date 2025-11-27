import java.io.PrintWriter;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;



public class CartItemController implements BaseController {
    private final CartItemService cartItemService;
    private final HttpUtil httpUtil;
    private final AuthService authService;

    public CartItemController(CartItemService cartItemService, HttpUtil httpUtil, AuthService authService) {
        this.cartItemService = cartItemService;
        this.httpUtil = httpUtil;
        this.authService = authService;
    }


    public void handleGet(String path, String fullPath, PrintWriter writer,
                          BufferedOutputStream dataOut, BufferedReader reader,
                          Map<String, String> headers) throws IOException {

        String cookieHeader = headers.get("Cookie");
        Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
        if (userId == null) return;

        switch (path) {
        case "/api/cart-items/update": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                cartItemService.editCartItemPage(writer, dataOut, id);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        case "/api/cart-items/delete": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                cartItemService.deleteCartItem(id, writer, dataOut);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        default:
            httpUtil.send404(writer, dataOut);
        }
    }


    public void handlePost(String path, String fullPath, PrintWriter writer,
                           BufferedOutputStream dataOut, BufferedReader reader,
                           Map<String, String> headers) throws IOException {

        String cookieHeader = headers.get("Cookie");
        Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
        if (userId == null) return;

        switch (path) {
        case "/api/cart-items/add":
            cartItemService.createCartItem(reader, writer, dataOut, headers);
            break;

        case "/api/cart-items/update":
            cartItemService.updateCartItem(reader, writer, dataOut, headers);
            break;

        default:
            httpUtil.send404(writer, dataOut);
        }
    }
}
