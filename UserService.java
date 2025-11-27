import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.NoSuchElementException;

public class UserService {
	private final HttpUtil httpUtil;
	private final UserRepository userRepository;

	public UserService(HttpUtil httpUtil, UserRepository userRepository) {
		this.httpUtil = httpUtil;
		this.userRepository = userRepository;
	}
	

	public void updateUser(BufferedReader reader, PrintWriter writer, BufferedOutputStream dataOut,
	                       Map<String, String> headers) {
		try {
			int contentLength = headers.containsKey("Content-Length") ?
			                    Integer.parseInt(headers.get("Content-Length")) : 0;
			Map<String, String> params = httpUtil.parsePostParams(reader, contentLength);

			long id = Long.parseLong(params.get("id"));
			String email = params.get("email");
			String password = params.get("password");

			User existingUser = getUserById(id);
			existingUser.setEmail(email);
			existingUser.setPassword(password);

			userRepository.save(existingUser);

			httpUtil.redirect(writer, dataOut, "/api/users");
		} catch (Exception e) {
			System.err.println("Ошибка при обновлении пользователя: " + e.getMessage());
			e.printStackTrace();
			try {
				httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
			} catch (IOException ex) {
				ex.printStackTrace();
			}
		}
	}




	public void deleteUser(long id, PrintWriter writer, BufferedOutputStream dataOut) {
		try {
			boolean ok = userRepository.deleteById(id);
			if (!ok) {
				httpUtil.sendResponse(writer, dataOut, "User not found", "text/html", 404);
				return;
			}

			httpUtil.redirect(writer, dataOut, "/api/users");
		} catch (Exception e) {
			System.err.println("Ошибка при удалении пользователя: " + e.getMessage());
			e.printStackTrace();
			try {
				httpUtil.sendResponse(writer, dataOut, "500 Internal Server Error", "text/html", 500);
			} catch (IOException ex) {
				ex.printStackTrace();
			}
		}
	}



	public User getUserById(Long userId) {
		return userRepository.findById(userId)
		       .orElseThrow(() -> new NoSuchElementException("User with id " + userId + " not found"));
	}



	public void editUserPage(PrintWriter writer, BufferedOutputStream dataOut, long id) {
		try {
			User user = getUserById(id);
			if (user == null) {
				httpUtil.sendResponse(writer, dataOut, "User not found", "text/html", 404);
				return;
			}

			String html = new String(Files.readAllBytes(Paths.get("html/edit-user.html")), StandardCharsets.UTF_8);
			html = html.replace("{{id}}", String.valueOf(user.getId()))
			       .replace("{{email}}", user.getEmail())
			       .replace("{{password}}", user.getPassword());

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


	



	

}