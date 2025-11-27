import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpUtil {

    private static final int HTTP_OK = 200;
    private static final int HTTP_FOUND = 302;
    private static final int HTTP_NOT_FOUND = 404;
    private static final int HTTP_INTERNAL_ERROR = 500;

    private static final String MIME_HTML = "text/html";
    private static final String MIME_TEXT = "text/plain";

    public String getRequestLine(BufferedReader reader) throws IOException {
        return reader.readLine();
    }

    public Map<String, String> parseQueryParams(String path) {
        Map<String, String> params = new HashMap<>();
        if (!path.contains("?")) {
            return params;
        }

        String query = path.substring(path.indexOf("?") + 1);
        String[] pairs = query.split("&");

        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                params.put(
                    kv[0],
                    URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                );
            }
        }
        return params;
    }



    public Map<String, String> parsePostParams(BufferedReader reader, int contentLength) throws IOException {
        Map<String, String> params = new HashMap<>();
        if (contentLength > 0) {
            char[] buf = new char[contentLength];
            int read = reader.read(buf, 0, contentLength);
            if (read > 0) {
                String body = new String(buf, 0, read);
                for (String pair : body.split("&")) {
                    int idx = pair.indexOf('=');
                    if (idx >= 0) {
                        String name = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                        String value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                        params.put(name, value);
                    }
                }
            }
        }
        return params;
    }



    public String extractCookieHeader(BufferedReader reader) throws IOException {
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            if (line.startsWith("Cookie:")) {
                return line.substring("Cookie:".length()).trim();
            }
        }
        return null;
    }

    public Map<String, String> parseCookies(String cookieHeader) {
        Map<String, String> cookies = new HashMap<>();
        if (cookieHeader == null) return cookies;
        String[] parts = cookieHeader.split(";");
        for (String p : parts) {
            p = p.trim();
            int idx = p.indexOf('=');
            if (idx > 0) {
                cookies.put(p.substring(0, idx), p.substring(idx + 1));
            }
        }
        return cookies;
    }

    public String getSessionIdFromCookie(String cookieHeader) {
        if (cookieHeader == null) return null;
        Map<String, String> cookies = parseCookies(cookieHeader);
        return cookies.get("SESSIONID");
    }

    public void sendResponse(PrintWriter writer, BufferedOutputStream out,
                             String body, String contentType, int statusCode) throws IOException {
        byte[] data = body.getBytes(StandardCharsets.UTF_8);

        writer.println("HTTP/1.1 " + statusCode + " " + getStatusText(statusCode));
        writer.println("Content-Type: " + contentType + "; charset=UTF-8");
        writer.println("Content-Length: " + data.length);
        writer.println();
        writer.flush();

        out.write(data);
        out.flush();
    }

    public void sendFile(PrintWriter writer, BufferedOutputStream out,
                         String filePath, String contentType) throws IOException {
        File file = new File(filePath);
        if (!file.exists()) {
            send404(writer, out);
            return;
        }

        byte[] data = new byte[(int) file.length()];
        try (FileInputStream fis = new FileInputStream(file)) {
            fis.read(data);
        }

        writer.println("HTTP/1.1 " + HTTP_OK + " OK");
        writer.println("Content-Type: " + contentType);
        writer.println("Content-Length: " + data.length);
        writer.println();
        writer.flush();

        out.write(data);
        out.flush();
    }

    public void send404(PrintWriter writer, BufferedOutputStream out) throws IOException {
        sendResponse(writer, out, "404 Not Found", MIME_HTML, HTTP_NOT_FOUND);
    }

    public void redirect(PrintWriter writer, BufferedOutputStream out, String location) throws IOException {
        writer.println("HTTP/1.1 " + HTTP_FOUND + " Found");
        writer.println("Location: " + location);
        writer.println("Content-Length: 0");
        writer.println();
        writer.flush();
        out.flush();
    }

    public void redirectWithCookie(PrintWriter writer, BufferedOutputStream out,
                                   String location, String cookieName, String cookieValue) throws IOException {
        writer.println("HTTP/1.1 " + HTTP_FOUND + " Found");
        writer.println("Location: " + location);

        if (cookieValue == null || cookieValue.isEmpty()) {
            writer.println("Set-Cookie: " + cookieName + "=; Path=/; Max-Age=0");
        } else {
            writer.println("Set-Cookie: " + cookieName + "=" + cookieValue + "; Path=/; HttpOnly");
        }

        writer.println("Content-Length: 0");
        writer.println();
        writer.flush();
    }

    private String getStatusText(int code) {
        switch (code) {
        case HTTP_OK: return "OK";
        case HTTP_FOUND: return "Found";
        case HTTP_NOT_FOUND: return "Not Found";
        case HTTP_INTERNAL_ERROR: return "Internal Server Error";
        default: return "Unknown";
        }
    }

    public Map<String, String> parseHeaders(BufferedReader reader) throws IOException {
        Map<String, String> headers = new HashMap<>();
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int idx = line.indexOf(":");
            if (idx > 0) {
                String key = line.substring(0, idx).trim();
                String value = line.substring(idx + 1).trim();
                headers.put(key, value);
            }
        }
        return headers;
    }



    public void send403(PrintWriter writer, BufferedOutputStream dataOut) throws IOException {
        sendResponse(writer, dataOut,
                     "<h1 style='color:red'>403 Доступ запрещён</h1>",
                     "text/html", 403);
    }



}