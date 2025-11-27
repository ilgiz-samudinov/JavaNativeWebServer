import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;

public class AuthController implements BaseController {
    private final AuthService authService;
    private final SessionManager sessionManager;
    private final HttpUtil httpUtil;

    public AuthController(AuthService authService, SessionManager sessionManager, HttpUtil httpUtil) {
        this.authService = authService;
        this.sessionManager = sessionManager;
        this.httpUtil = httpUtil;
    }

    
    public void handleGet(String path, String fullPath, PrintWriter writer,
                          BufferedOutputStream dataOut, BufferedReader reader,
                          Map<String, String> headers) throws IOException {
        switch (path) {
        case "/register":
            authService.registerPage(writer, dataOut);
            break;
        case "/login":
            authService.loginPage(writer, dataOut);
            break;
        case "/logout":
            String cookieHeader = headers.get("Cookie");
            String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
            authService.logout(writer, dataOut, sessionId);
            break;
        case "/profile":
            cookieHeader = headers.get("Cookie");
            if (!requireAuth(cookieHeader, writer, dataOut)) return;
            Long userId = sessionManager.getUserIdBySession(httpUtil.getSessionIdFromCookie(cookieHeader));
            authService.profilePage(writer, dataOut, userId);
            break;
        default:
            httpUtil.send404(writer, dataOut);
            break;
        }
    }

    
    public void handlePost(String path, String fullPath, PrintWriter writer,
                           BufferedOutputStream dataOut, BufferedReader reader,
                           Map<String, String> headers) throws IOException {
        switch (path) {
        case "/register":
            authService.register(reader, writer, dataOut, headers);
            break;
        case "/login":
            authService.login(reader, writer, dataOut, headers);
            break;
        default:
            httpUtil.send404(writer, dataOut);
            break;
        }
    }

    private boolean requireAuth(String cookieHeader, PrintWriter writer,
                                BufferedOutputStream dataOut) throws IOException {
        String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
        if (sessionId == null || sessionManager.getUserIdBySession(sessionId) == null) {
            httpUtil.redirect(writer, dataOut, "/login");
            return false;
        }
        return true;
    }
}