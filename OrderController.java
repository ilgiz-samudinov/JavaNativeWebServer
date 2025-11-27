import java.io.PrintWriter;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

public class OrderController implements BaseController {
    private final OrderService orderService;
    private final HttpUtil httpUtil;
    private final AuthService authService;

    public OrderController(OrderService orderService, HttpUtil httpUtil, AuthService authService) {
        this.orderService = orderService;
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
        Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
        if (userId == null) return;

        switch (path) {
        case "/api/orders":
            orderService.findAllOrdersByUserIdPage(reader, writer, dataOut, headers);
            break;

        case "/api/orders/delete": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                orderService.deleteOrder(id, writer, dataOut);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        case "/api/orders/view-items": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                orderService.viewOrderItemsPage(reader, writer, dataOut, id);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        default:
            httpUtil.send404(writer, dataOut);
        }
    }

    public void handlePost(String path,
                           String fullPath,
                           PrintWriter writer,
                           BufferedOutputStream dataOut,
                           BufferedReader reader,
                           Map<String, String> headers) throws IOException {

        String cookieHeader = headers.get("Cookie");
        Long userId = authService.requireAuth(cookieHeader, writer, dataOut);
        if (userId == null) return;

        switch (path) {
        case "/api/orders":
            orderService.createOrder(reader, writer, dataOut, headers);
            break;

        case "/api/orders/pay": {
            Map<String, String> params = httpUtil.parsePostParams(reader, Integer.parseInt(headers.get("Content-Length")));
            String orderIdStr = params.get("orderId");
            if (orderIdStr != null) {
                long orderId = Long.parseLong(orderIdStr);
                orderService.payOrder(orderId, writer, dataOut);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        default:
            httpUtil.send404(writer, dataOut);
        }
    }
}
