import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Client implements Runnable {
    private final Socket socket;
    private final HttpUtil httpUtil;
    private final UserController userController;
    private final ProductController productController;
    private final CartController cartController;
    private final CartItemController cartItemController;
    private final OrderController orderController;
    private final AuthController authController;
    private final ConcurrentLinkedQueue<Socket> sockets;

    public Client(Socket socket,
                  HttpUtil util,
                  UserController userController,
                  ProductController productController,
                  CartController cartController,
                  CartItemController cartItemController,
                  OrderController orderController,
                  AuthController authController,
                  ConcurrentLinkedQueue<Socket> sockets) {
        this.socket = socket;
        this.httpUtil = util;
        this.userController = userController;
        this.productController = productController;
        this.cartController = cartController;
        this.cartItemController = cartItemController;
        this.orderController = orderController;
        this.authController = authController;
        this.sockets = sockets;
    }

    public void run() {
        try (
                InputStream in = socket.getInputStream();
                OutputStream out = socket.getOutputStream();
                PrintWriter writer = new PrintWriter(out, true);
                BufferedOutputStream dataOut = new BufferedOutputStream(out);
                BufferedReader reader = new BufferedReader(new InputStreamReader(in))
        ) {
            String requestLine = reader.readLine();
            if (requestLine == null) return;

            String[] rq = requestLine.split(" ");
            if (rq.length < 2) return;

            String method = rq[0];
            String full = rq[1];
            String path = full.split("\\?")[0];

            Map<String, String> headers = httpUtil.parseHeaders(reader);

            if (path.startsWith("/register") || path.startsWith("/login")
                    || path.startsWith("/logout") || path.startsWith("/profile"))
                authController.handleRequest(method, path, full, writer, dataOut, reader, headers);
            else if (path.startsWith("/api/users"))
                userController.handleRequest(method, path, full, writer, dataOut, reader, headers);
            else if (path.startsWith("/api/products") || path.equals("/"))
                productController.handleRequest(method, path, full, writer, dataOut, reader, headers);
            else if (path.startsWith("/api/carts"))
                cartController.handleRequest(method, path, full, writer, dataOut, reader, headers);
            else if (path.startsWith("/api/cart-items"))
                cartItemController.handleRequest(method, path, full, writer, dataOut, reader, headers);
            else if (path.startsWith("/api/orders"))
                orderController.handleRequest(method, path, full, writer, dataOut, reader, headers);
            else
                httpUtil.send404(writer, dataOut);

        } catch (Exception ignored) {
        } finally {
            try {
                socket.close();
            } catch (Exception ignored) {}
            sockets.remove(socket);
        }
    }
}
