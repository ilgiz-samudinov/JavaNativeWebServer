import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;

public class ProductService {
    private final HttpUtil httpUtil;
    private final ProductRepository productRepository;

    public ProductService(HttpUtil httpUtil, ProductRepository productRepository) {
        this.httpUtil = httpUtil;
        this.productRepository = productRepository;
    }

    public void createProduct(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                              Map<String, String> headers) {
        try {
            int contentLength = headers.containsKey("Content-Length") ?
                                Integer.parseInt(headers.get("Content-Length")) : 0;
            Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

            String title = params.get("title");
            String description = params.get("description");
            String price = params.get("price");
            Product product = new Product(null, title, description, Long.parseLong(price));

            productRepository.save(product);
            if (product == null) {
                httpUtil.sendResponse(writer, dataOut, "Invalid product data", "text/html", 400);
                return;
            }

            httpUtil.redirect(writer, dataOut, "/api/products");
        } catch (IOException e) {
            System.err.println("Ошибка при создании продукта: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public void updateProduct(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                              Map<String, String> headers) {
        try {
            int contentLength = headers.containsKey("Content-Length") ?
                                Integer.parseInt(headers.get("Content-Length")) : 0;
            Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

            Long id = Long.parseLong(params.get("id"));
            String title = params.get("title");
            String description = params.get("description");
            long price = Long.parseLong(params.get("price"));

            Product existingProduct = getProductById(id);
            if (existingProduct == null) {
                httpUtil.sendResponse(writer, dataOut, "Product not found", "text/html", 404);
                return;
            }

            existingProduct.setTitle(title);
            existingProduct.setDescription(description);
            existingProduct.setPrice(price);

            productRepository.save(existingProduct);

            httpUtil.redirect(writer, dataOut, "/api/products");
        } catch (Exception e) {
            System.err.println("Ошибка при обновлении product: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public void deleteProduct(long id, PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            boolean ok = productRepository.deleteById(id);
            if (!ok) {
                httpUtil.sendResponse(writer, dataOut, "Product not found", "text/html", 404);
                return;
            }

            httpUtil.redirect(writer, dataOut, "/api/products");
        } catch (Exception e) {
            System.err.println("Ошибка при удалении product: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public void findAllProductsPage(PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            String template = new String(
                Files.readAllBytes(Paths.get("html/products.html")),
                StandardCharsets.UTF_8
            );

            StringBuilder productList = new StringBuilder();

            for (Product product : productRepository.findAll()) {
                productList.append("<div class='card'>")
                .append("<h3>").append(product.getTitle()).append("</h3>")
                .append("<p>").append(product.getDescription()).append("</p>")
                .append("<p><b>Цена:</b> ").append(product.getPrice()).append("</p>")
                .append("<div class='actions'>")
                .append("<a href='/api/products/view?id=").append(product.getId()).append("'>Просмотр</a> | ")
                .append("<a href='/api/products/update?id=").append(product.getId()).append("'>Редактировать</a> | ")
                .append("<a href='/api/products/delete?id=").append(product.getId()).append("'>Удалить</a>")
                .append("</div>")
                .append("</div>");
            }

            String html = template.replace("{{products}}", productList.toString());
            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);

        } catch (IOException e) {
            System.err.println("Ошибка при загрузке страницы продуктов: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



    public void editProductPage(PrintWriter writer, BufferedOutputStream dataOut, long id) {
        try {
            Product product = getProductById(id);
            if (product == null) {
                httpUtil.sendResponse(writer, dataOut, "product not found", "text/html", 404);
                return;
            }

            String html = new String(Files.readAllBytes(Paths.get("html/edit-product.html")), StandardCharsets.UTF_8);
            html = html.replace("{{id}}", String.valueOf(product.getId()))
                   .replace("{{title}}", product.getTitle())
                   .replace("{{description}}", product.getDescription())
                   .replace("{{price}}", String.valueOf(product.getPrice()));

            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке страницы редактирования: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    public void viewProductPage(PrintWriter writer, BufferedOutputStream dataOut, long id) {
        try {

            Product product = getProductById(id, writer, dataOut);
            if (product == null) {
                return;
            }

            String template = new String(Files.readAllBytes(Paths.get("html/product.html")), StandardCharsets.UTF_8);
            String html = template
                          .replace("{{id}}", String.valueOf(product.getId()))
                          .replace("{{title}}", product.getTitle())
                          .replace("{{description}}", product.getDescription())
                          .replace("{{price}}", String.valueOf(product.getPrice()));

            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке страницы продукта: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



    public void viewProductDetailsPage(PrintWriter writer, BufferedOutputStream dataOut, long id) {
        try {

            Product product = getProductById(id, writer, dataOut);
            if (product == null) {
                return;
            }

            String template = new String(Files.readAllBytes(Paths.get("html/product-details.html")), StandardCharsets.UTF_8);
            String html = template
                          .replace("{{id}}", String.valueOf(product.getId()))
                          .replace("{{title}}", product.getTitle())
                          .replace("{{description}}", product.getDescription())
                          .replace("{{price}}", String.valueOf(product.getPrice()));

            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке страницы продукта: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



    public Product getProductById(Long id) {
        return productRepository.findById(id).orElse(null);
    }


    public Product getProductById(Long id, PrintWriter writer, BufferedOutputStream dataOut) throws IOException {
        return productRepository.findById(id).orElseGet(() -> {
            try {
                httpUtil.sendResponse(writer, dataOut, "Product not found", "text/html", 404);
            } catch (IOException e) {
                e.printStackTrace();
            }
            return null;
        });
    }


    public void findAllProductsPageClient(PrintWriter writer, BufferedOutputStream dataOut) {
        try {
            String template = new String(
                Files.readAllBytes(Paths.get("html/index.html")),
                StandardCharsets.UTF_8
            );

            StringBuilder productList = new StringBuilder();

            for (Product product : productRepository.findAll()) {
                productList.append("<div class='card'>")
                .append("<h3>").append(product.getTitle()).append("</h3>")
                .append("<p>").append(product.getDescription()).append("</p>")
                .append("<p><b>Цена:</b> ").append(product.getPrice()).append("</p>")
                .append("<div class='actions'>")
                .append("<a class='view' href='/api/products/view-details?id=").append(product.getId()).append("'>Просмотр</a>")
                .append("<form method='POST' action='/api/cart-items/add' style='display:inline;'>")
                .append("<input type='hidden' name='productId' value='").append(product.getId()).append("'>")
                .append("<button type='submit' class='cart-btn'>В корзину</button>")

                .append("</form>")
                .append("</div>")
                .append("</div>");
            }


            String html = template.replace("{{products}}", productList.toString());
            httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);

        } catch (IOException e) {
            System.err.println("Ошибка при загрузке страницы продуктов: " + e.getMessage());
            e.printStackTrace();
            try {
                httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }


}
