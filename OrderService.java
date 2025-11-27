import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;


public class OrderService {

    private final HttpUtil httpUtil;
    private final OrderRepository orderRepository;
    private final UserService userService;
    private final CartService cartService;
    private final OrderItemRepository orderItemRepository;
    private final SessionManager sessionManager;
    private final ProductService productService;

    public OrderService(HttpUtil httpUtil, OrderRepository orderRepository,
                        UserService userService, CartService cartService,
                        OrderItemRepository orderItemRepository,
                        SessionManager sessionManager,
                        ProductService productService) {
        this.httpUtil = httpUtil;
        this.orderRepository = orderRepository;
        this.userService = userService;
        this.cartService = cartService;
        this.orderItemRepository = orderItemRepository;
        this.sessionManager = sessionManager;
        this.productService = productService;
    }


    public void createOrder(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                            Map<String, String> headers) {
        try {

            int contentLength = 0;
            if (headers.containsKey("Content-Length")) {
                contentLength = Integer.parseInt(headers.get("Content-Length"));
            }
            Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

            String cookieHeader = headers.get("Cookie");
            String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
            Long userId = sessionManager.getUserIdBySession(sessionId);

            if (userId == null) {
                httpUtil.redirect(writer, dataOut, "/login");
                return;
            }

            Cart cart = cartService.getOrCreateCartByUserId(userId);
            if (cart == null || cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
                httpUtil.sendResponse(writer, dataOut, "Cart is empty", "text/html", 400);
                return;
            }

            Order order = new Order(null, userId);
            Order savedOrder = orderRepository.save(order);

            Long orderId = savedOrder.getId();

            for (CartItem cartItem : cart.getCartItems()) {
                OrderItem orderItem = new OrderItem(
                    null,
                    orderId,
                    cartItem.getProductId(),
                    cartItem.getQuantity(),
                    cartItem.getPrice()
                );
                orderItemRepository.save(orderItem);
                order.addItem(orderItem);
            }

            orderRepository.save(order);

            httpUtil.redirect(writer, dataOut, "/api/orders");

        } catch (NumberFormatException e) {
            System.err.println("Invalid user ID: " + e.getMessage());
            try {
                httpUtil.sendResponse(writer, dataOut, "Invalid user ID", "text/html", 400);
            } catch (IOException ex) { ex.printStackTrace(); }
        } catch (Exception e) {
            System.err.println("Ошибка при создании заказа: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) { ex.printStackTrace(); }
        }
    }


    public void deleteOrder(long id, PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            boolean ok = orderRepository.deleteById(id);
            if (!ok) {
                httpUtil.sendResponse(writer, dataOut, "Order not found", "text/html", 404);
                return;
            }
            httpUtil.redirect(writer, dataOut, "/api/orders");
        } catch (Exception e) {
            System.err.println("Ошибка при удалении заказа: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
               .orElseThrow(() -> new NoSuchElementException("Order with id " + id + " not found"));
    }


    public List<Order> findAllOrdersByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }

        return orderRepository.findAll().stream()
               .filter(o -> Objects.equals(o.getUserId(), userId))
               .collect(Collectors.toList());
    }



    public List<OrderItem> getOrderItemsByOrderId(Long orderId) {
        if (orderId == null) {
            return List.of();
        }
        return orderItemRepository.findAll().stream()
               .filter(item -> Objects.equals(item.getOrderId(), orderId))
               .toList();
    }




    public void payOrder(long orderId, PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            Order order = getOrderById(orderId);
            OrderStatus current = order.getOrderStatus();
            if (current == null) current = OrderStatus.NEW;

            if (current != OrderStatus.NEW && current != OrderStatus.PENDING) {
                httpUtil.sendResponse(writer, dataOut, "Заказ уже обработан", "text/html", 400);
                return;
            }

            try {
                Thread.sleep(2000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }

            boolean success = Math.random() >= 0.1;

            if (success) {
                order.setOrderStatus(OrderStatus.PAID);
            } else {
                order.setOrderStatus(OrderStatus.CANCELLED);
            }

            orderRepository.save(order);
            httpUtil.redirect(writer, dataOut, "/api/orders/view-items?id=" + orderId);

        } catch (NoSuchElementException e) {
            try {
                httpUtil.sendResponse(writer, dataOut, "Order not found", "text/html", 404);
            } catch (IOException ex) {}
        } catch (Exception e) {
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {}
        }
    }







    public void viewOrderItemsPage(BufferedReader reader,
                                   PrintWriter writer,
                                   BufferedOutputStream dataOut,
                                   Long id) {
        try {
            Order order = getOrderById(id);
            List<OrderItem> items = getOrderItemsByOrderId(id);

            String template = new String(Files.readAllBytes(Paths.get("html/order-items.html")), StandardCharsets.UTF_8);
            String itemsHtml;
            long total = 0L;

            if (items.isEmpty()) {
                itemsHtml = "<p class='empty'>В этом заказе нет товаров.</p>";
            } else {
                StringBuilder sb = new StringBuilder();
                sb.append("<table>")
                .append("<thead><tr>")
                .append("<th>ID</th>")
                .append("<th>Название товара</th>")
                .append("<th>Количество</th>")
                .append("<th>Цена за единицу</th>")
                .append("<th>Итого</th>")
                .append("</tr></thead><tbody>");

                for (OrderItem item : items) {
                    long lineTotal = (long) item.getQuantity() * item.getPrice();
                    total += lineTotal;
                    Product product = productService.getProductById(item.getProductId());
                    String productTitle = product != null ? product.getTitle() : "Товар удалён";

                    sb.append("<tr>")
                    .append("<td>").append(item.getId() != null ? item.getId() : "").append("</td>")
                    .append("<td>").append(productTitle).append("</td>")
                    .append("<td>").append(item.getQuantity() != null ? item.getQuantity() : 0).append("</td>")
                    .append("<td>").append(item.getPrice()).append("</td>")
                    .append("<td>").append(lineTotal).append("</td>")
                    .append("</tr>");
                }

                sb.append("</tbody></table>");
                itemsHtml = sb.toString();
            }

            String statusHtml;
            OrderStatus orderStatus = order.getOrderStatus();
            if (orderStatus == null) orderStatus = OrderStatus.NEW;

            switch (orderStatus) {
            case NEW -> {
                    statusHtml = "<form method='POST' action='/api/orders/pay'>"
                    + "<input type='hidden' name='orderId' value='" + order.getId() + "'>"
                    + "<button type='submit'>Оплатить</button>"
                    + "</form>";
                }
            case PAID -> {
                    statusHtml = "<p style='color:green;font-weight:bold;'>Заказ оплачен</p>";
                }
            case CANCELLED, DELIVERED, SHIPPED, PROCESSING, PENDING -> {
                    statusHtml = "<p>Статус: " + orderStatus.name() + "</p>";
                }
            default -> {
                        statusHtml = "<p style='color:red;font-weight:bold;'>Ошибка оплаты, попробуйте снова</p>"
                                     + "<form method='POST' action='/api/orders/pay'>"
                                     + "<input type='hidden' name='orderId' value='" + order.getId() + "'>"
                                     + "<button type='submit'>Оплатить снова</button>"
                                     + "</form>";
                    }
                }



            String html = template
                          .replace("{{orderId}}", String.valueOf(id))
                          .replace("{{items_table}}", itemsHtml)
                          .replace("{{total}}", String.valueOf(total))
                          .replace("{{order_status}}", statusHtml);

            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);

        } catch (IOException | NumberFormatException | NoSuchElementException e) {
            System.err.println("Ошибка при отображении деталей заказа: " + e.getMessage());
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }





    public void findAllOrdersByUserIdPage(BufferedReader reader,
                                          PrintWriter writer,
                                          BufferedOutputStream dataOut,
                                          Map<String, String> headers) {
        try {
            String template = new String(Files.readAllBytes(Paths.get("html/orders.html")),
                                         StandardCharsets.UTF_8);

            String cookieHeader = headers.get("Cookie");
            String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
            Long userId = sessionManager.getUserIdBySession(sessionId);

            if (userId == null) {
                httpUtil.redirect(writer, dataOut, "/login");
                return;
            }

            List<Order> orders = findAllOrdersByUserId(userId);
            StringBuilder ordersHtml = new StringBuilder();

            if (orders.isEmpty()) {
                ordersHtml.append("<p class='empty'>У пользователя нет заказов.</p>");
            } else {
                for (Order order : orders) {
                    // Определяем статус для каждого заказа
                    OrderStatus orderStatus = order.getOrderStatus();
                    if (orderStatus == null) orderStatus = OrderStatus.NEW;

                    String statusHtml;
                    switch (orderStatus) {
                    case NEW -> {
                            statusHtml = "<form method='POST' action='/api/orders/pay'>"
                            + "<input type='hidden' name='orderId' value='" + order.getId() + "'>"
                            + "<button type='submit'>Оплатить</button>"
                            + "</form>";
                        }
                    case PAID -> {
                            statusHtml = "<p style='color:green;font-weight:bold;'>Заказ оплачен</p>";
                        }
                    case CANCELLED, DELIVERED, SHIPPED, PROCESSING, PENDING -> {
                            statusHtml = "<p>Статус: " + orderStatus.name() + "</p>";
                        }
                    default -> {
                                statusHtml = "<p style='color:red;font-weight:bold;'>Ошибка оплаты, попробуйте снова</p>"
                                             + "<form method='POST' action='/api/orders/pay'>"
                                             + "<input type='hidden' name='orderId' value='" + order.getId() + "'>"
                                             + "<button type='submit'>Оплатить снова</button>"
                                             + "</form>";
                            }
                        }

                    ordersHtml.append("<div class='card'>")
                    .append("<p><b>ID:</b> ").append(order.getId()).append("</p>")
                    .append("<p><b>Status:</b> ").append(order.getOrderStatus()).append("</p>")
                    .append("<p><b>Total Price:</b> ").append(order.getTotalPrice()).append("</p>")
                    .append("<div class='actions'>")
                    .append(statusHtml)  // Добавляем кнопку оплаты здесь
                    .append("<a class='view-btn' href='/api/orders/view-items?id=")
                    .append(order.getId())
                    .append("'>Просмотр деталей</a>")
                    .append("</div>")
                    .append("</div>");
                }
            }

            String html = template
                          .replace("{{userId}}", String.valueOf(userId))
                          .replace("{{orders}}", ordersHtml.toString());

            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);

        } catch (IOException e) {
            System.err.println("Ошибка при отображении заказов пользователя: " + e.getMessage());
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



}
