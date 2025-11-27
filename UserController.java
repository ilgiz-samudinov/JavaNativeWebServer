import java.io.PrintWriter;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;




public class UserController implements BaseController {
    private final UserService userService;
    private final HttpUtil httpUtil;
    private final AuthService authService;

    public UserController(UserService userService, HttpUtil httpUtil, AuthService authService) {
        this.userService = userService;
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
        case "/api/users/update": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                userService.editUserPage(writer, dataOut, id);
            } else {
                httpUtil.send404(writer, dataOut);
            }
            break;
        }

        case "/api/users/delete": {
            Map<String, String> params = httpUtil.parseQueryParams(fullPath);
            String idStr = params.get("id");
            if (idStr != null) {
                long id = Long.parseLong(idStr);
                userService.deleteUser(id, writer, dataOut);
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
        case "/api/users/update":
            userService.updateUser(reader, writer, dataOut, headers);
            break;

        default:
            httpUtil.send404(writer, dataOut);
        }
    }
}
