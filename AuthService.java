import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;

public class AuthService {
    private final UserRepository userRepository;
    private final SessionManager sessionManager;
    private final HttpUtil httpUtil;

    public AuthService(UserRepository userRepository, SessionManager sessionManager, HttpUtil httpUtil) {
        this.userRepository = userRepository;
        this.sessionManager = sessionManager;
        this.httpUtil = httpUtil;
    }


    public void registerPage(PrintWriter writer, BufferedOutputStream dataOut) throws IOException {
        httpUtil.sendFile(writer, dataOut, "html/register.html", "text/html");
    }



    public void loginPage(PrintWriter writer, BufferedOutputStream dataOut) throws IOException {
        httpUtil.sendFile(writer, dataOut, "html/login.html", "text/html");
    }



    public void register(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                         Map<String, String> headers) throws IOException {
        int contentLength = headers.containsKey("Content-Length") ?
                            Integer.parseInt(headers.get("Content-Length")) : 0;
        Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

        String email = params.get("email");
        String password = params.get("password");
        String passwordConfirm = params.get("passwordConfirm");

        if (email == null || email.trim().isEmpty()) {
            sendError(writer, dataOut, "html/register.html", "Email не может быть пустым");
            return;
        }

        if (password == null || password.trim().isEmpty()) {
            sendError(writer, dataOut, "html/register.html", "Пароль не может быть пустым");
            return;
        }

        if (!password.equals(passwordConfirm)) {
            sendError(writer, dataOut, "html/register.html", "Пароли не совпадают");
            return;
        }

        if (password.length() < 6) {
            sendError(writer, dataOut, "html/register.html", "Пароль должен быть минимум 6 символов");
            return;
        }

        Optional<User> existing = userRepository.findAll().stream()
                                  .filter(u -> u.getEmail().equals(email))
                                  .findFirst();

        if (existing.isPresent()) {
            sendError(writer, dataOut, "html/register.html", "Email уже зарегистрирован");
            return;
        }

        String roleParam = params.get("role");
        Role role = Role.ROLE_USER;
        if (roleParam != null && !roleParam.isEmpty()) {
            role = Role.fromString(roleParam);
        }

        User newUser = new User(null, email, PasswordHasher.hashPassword(password), role);
        userRepository.save(newUser);
        httpUtil.redirect(writer, dataOut, "/login");
    }



    public void login(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
                      Map<String, String> headers) throws IOException {
        int contentLength = headers.containsKey("Content-Length") ?
                            Integer.parseInt(headers.get("Content-Length")) : 0;
        Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

        String email = params.get("email");
        String password = params.get("password");

        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            sendError(writer, dataOut, "html/login.html", "Email и пароль обязательны");
            return;
        }

        Optional<User> userOpt = userRepository.findAll().stream()
                                 .filter(u -> u.getEmail().equals(email))
                                 .findFirst();

        if (!userOpt.isPresent() || !PasswordHasher.verifyPassword(password, userOpt.get().getPassword())) {
            sendError(writer, dataOut, "html/login.html", "Неверный email или пароль");
            return;
        }

        User user = userOpt.get();
        String sessionId = sessionManager.createSession(user.getId());

        
        String redirectPath = "/";
        if (user.getRole() == Role.ROLE_SELLER) {
            redirectPath = "/api/products";
        }

        httpUtil.redirectWithCookie(writer, dataOut, redirectPath, "SESSIONID", sessionId);
    }


    public void logout(PrintWriter writer, BufferedOutputStream dataOut, String sessionId) throws IOException {
        if (sessionId != null) {
            sessionManager.removeSession(sessionId);
        }
        httpUtil.redirectWithCookie(writer, dataOut, "/login", "SESSIONID", "");
    }

    public void profilePage(PrintWriter writer, BufferedOutputStream dataOut, Long userId) throws IOException {
        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            httpUtil.send404(writer, dataOut);
            return;
        }

        User user = userOpt.get();
        String template = new String(Files.readAllBytes(Paths.get("html/profile.html")), StandardCharsets.UTF_8);
        String html = template
                      .replace("{{email}}", user.getEmail())
                      .replace("{{id}}", String.valueOf(user.getId()))
                      .replace("{{role}}", user.getRole().name());

        httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
    }



    private void sendError(PrintWriter writer, BufferedOutputStream dataOut, String filePath, String error) throws IOException {
        String template = new String(Files.readAllBytes(Paths.get(filePath)), StandardCharsets.UTF_8);
        String html = template.replace("{{error}}", "<p style='color: red;'>" + error + "</p>");
        httpUtil.sendResponse(writer, dataOut, html, "text/html", 200);
    }



    public boolean requireRole(String cookieHeader, String requiredRole,
                               PrintWriter writer, BufferedOutputStream dataOut) throws IOException {

        String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
        if (sessionId == null) {
            httpUtil.redirect(writer, dataOut, "/login");
            return false;
        }

        Long userId = sessionManager.getUserIdBySession(sessionId);
        if (userId == null) {
            httpUtil.redirect(writer, dataOut, "/login");
            return false;
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null || !requiredRole.equals(user.getRole().name())) {
            httpUtil.send403(writer, dataOut);
            return false;
        }

        return true;
    }


    public Long requireAuth(String cookieHeader, PrintWriter writer, BufferedOutputStream dataOut) throws IOException {
        String sessionId = httpUtil.getSessionIdFromCookie(cookieHeader);
        if (sessionId == null) {
            httpUtil.redirect(writer, dataOut, "/login");
            return null;
        }

        Long userId = sessionManager.getUserIdBySession(sessionId);
        if (userId == null) {
            httpUtil.redirect(writer, dataOut, "/login");
            return null;
        }

        return userId;
    }

}