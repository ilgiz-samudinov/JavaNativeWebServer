import java.io.PrintWriter;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

public interface BaseController {
    default void handleRequest(String method,
                               String path,
                               String fullPath,
                               PrintWriter writer,
                               BufferedOutputStream dataOut,
                               BufferedReader reader,
                               Map<String, String> headers) throws IOException {
        if ("GET".equals(method)) {
            handleGet(path, fullPath, writer, dataOut, reader, headers);
        } else if ("POST".equals(method)) {
            handlePost(path, fullPath, writer, dataOut, reader, headers);
        }
    }
    
    void handleGet(String path, String fullPath, PrintWriter writer, 
                   BufferedOutputStream dataOut, BufferedReader reader, 
                   Map<String, String> headers) throws IOException;
    
    void handlePost(String path, String fullPath, PrintWriter writer, 
                    BufferedOutputStream dataOut, BufferedReader reader, 
                    Map<String, String> headers) throws IOException;
}