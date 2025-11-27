import java.io.PrintWriter;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

public class CartController implements BaseController {

    private final CartService cartService;
    private final HttpUtil httpUtil;
    private final AuthService authService; 

    public CartController(CartService cartService, HttpUtil httpUtil, AuthService authService) {
        this.cartService = cartService;
        this.httpUtil = httpUtil;
        this.authService = authService;
    }

    
    public void handleGet(String path,
                          String fullPath,
                          PrintWriter writer,
                          BufferedOutputStream dataOut,
                          BufferedReader reader,
                          Map<String, String> headers) throws IOException {

        String cookieHeader = headers.get("Cookie");

        switch (path) {

        case "/api/carts": {
            Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
            if (userId == null) return;

            cartService.viewUserCartItemsPage(writer, dataOut, userId);
            break;
        }

        case "/api/carts/delete": {
            Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
            if (userId == null) return;

            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                cartService.deleteCart(id, writer, dataOut);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        default:
            httpUtil.send404(writer, dataOut);
            break;
        }
    }

    
    public void handlePost(String path,
                           String fullPath,
                           PrintWriter writer,
                           BufferedOutputStream dataOut,
                           BufferedReader reader,
                           Map<String, String> headers) throws IOException {

        String cookieHeader = headers.get("Cookie");

        switch (path) {

        case "/api/carts": {
            Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
            if (userId == null) return;

            cartService.createCart(reader, writer, dataOut, headers);
            break;
        }

        default:
            httpUtil.send404(writer, dataOut);
            break;
        }
    }
}
