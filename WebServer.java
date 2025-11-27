import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.Scanner;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class WebServer implements Runnable {
    private static final int THREAD_POOL_SIZE = 10;
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 5;
    private static final int ACCEPT_TIMEOUT_MS = 300;

    private final int port;
    private volatile boolean running = false;
    private ServerSocket serverSocket;
    private Thread mainThread;
    private Thread stopThread;
    private final ExecutorService executor;
    private final ConcurrentLinkedQueue<Socket> sockets = new ConcurrentLinkedQueue<>();

    private final HttpUtil httpUtil;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    private final SessionManager sessionManager;

    private final AuthService authService;

    private final UserService userService;
    private final ProductService productService;
    private final CartService cartService;
    private final CartItemService cartItemService;
    private final OrderService orderService;

    private final UserController userController;
    private final ProductController productController;
    private final CartController cartController;
    private final CartItemController cartItemController;
    private final OrderController orderController;
    private final AuthController authController;

    public WebServer(int port) {
        this.port = port;
        this.executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        this.httpUtil = new HttpUtil();

        this.productRepository = new ProductRepository();
        this.userRepository = new UserRepository();
        this.cartRepository = new CartRepository();
        this.cartItemRepository = new CartItemRepository();
        this.orderRepository = new OrderRepository();
        this.orderItemRepository = new OrderItemRepository();

        this.sessionManager = new SessionManager();

        this.authService = new AuthService(userRepository, sessionManager, httpUtil);

        this.userService = new UserService(httpUtil, userRepository);
        this.productService = new ProductService(httpUtil, productRepository);
        this.cartService = new CartService(cartRepository, httpUtil, userService, cartItemRepository, productService);
        this.cartItemService = new CartItemService(httpUtil, cartItemRepository, cartService, productService, sessionManager);
        this.orderService = new OrderService(httpUtil, orderRepository, userService, cartService, orderItemRepository, sessionManager, productService);

        this.userController = new UserController(userService, httpUtil, authService);
        this.productController = new ProductController(productService, httpUtil, authService);
        this.cartController = new CartController(cartService, httpUtil, authService);
        this.cartItemController = new CartItemController(cartItemService, httpUtil, authService);
        this.orderController = new OrderController(orderService, httpUtil, authService);
        this.authController = new AuthController(authService, sessionManager, httpUtil);
    }

    public void go() {
        if (running) return;
        running = true;
        mainThread = new Thread(this);
        mainThread.start();
    }

    public void run() {
        try {
            serverSocket = new ServerSocket(port);
            serverSocket.setSoTimeout(ACCEPT_TIMEOUT_MS);

            System.out.println("===================================");
            System.out.println("Server started on port " + port);
            System.out.println("Type 'stop' to shutdown the server");
            System.out.println("===================================");

            stopThread = new Thread(this::waitStopCommand);
            stopThread.start();

            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    sockets.add(socket);
                    executor.submit(new Client(socket,
                            httpUtil,
                            userController,
                            productController,
                            cartController,
                            cartItemController,
                            orderController,
                            authController,
                            sockets));
                } catch (SocketTimeoutException e) {
                } catch (IOException e) {
                    if (running) System.err.println("accept error: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            if (running) e.printStackTrace();
        } finally {
            shutdown();
        }
    }

    private void waitStopCommand() {
        Scanner sc = new Scanner(System.in);
        while (running && sc.hasNextLine()) {
            if (sc.nextLine().trim().equalsIgnoreCase("stop")) {
                running = false;
                break;
            }
        }
    }

    private void shutdown() {
        running = false;

        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) {}

        for (Socket s : sockets) {
            try {
                s.shutdownInput();
            } catch (Exception ignored) {}
            try {
                s.close();
            } catch (Exception ignored) {}
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ignored) {}

        System.out.println("Server stopped.");
    }
}
