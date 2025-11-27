import java.io.PrintWriter;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

public class ProductController implements BaseController {

    private final ProductService productService;
    private final HttpUtil httpUtil;
    private final AuthService authService;

    public ProductController(ProductService productService, HttpUtil httpUtil, AuthService authService) {
        this.productService = productService;
        this.httpUtil = httpUtil;
        this.authService = authService;
    }


    public void handleGet(String path, String fullPath, PrintWriter writer,
                          BufferedOutputStream dataOut, BufferedReader reader,
                          Map<String, String> headers) throws IOException {

        String cookieHeader = headers.get("Cookie");

        switch (path) {

        case "/":
            productService.findAllProductsPageClient(writer, dataOut);
            break;

        case "/api/products":
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            productService.findAllProductsPage(writer, dataOut);
            break;

        case "/api/products/create":
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            httpUtil.sendFile(writer, dataOut, "html/create-product.html", "text/html");
            break;

        case "/api/products/update": {
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                productService.editProductPage(writer, dataOut, id);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        case "/api/products/delete": {
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                productService.deleteProduct(id, writer, dataOut);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        case "/api/products/view": {
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                productService.viewProductPage(writer, dataOut, id);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        case "/api/products/view-details": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                productService.viewProductDetailsPage(writer, dataOut, id);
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

        switch (path) {

        case "/api/products":
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            productService.createProduct(reader, writer, dataOut, headers);
            break;

        case "/api/products/update":
            if (!authService.requireRole(cookieHeader, "ROLE_SELLER", writer, dataOut)) return;
            productService.updateProduct(reader, writer, dataOut, headers);
            break;

        default:
            httpUtil.send404(writer, dataOut);
        }
    }
}
