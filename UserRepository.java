import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

public class UserRepository extends BaseRepository<User> {

    public UserRepository() {
        super("users.csv");
    }

    
    protected String entityToLine(User entity) {
        return entity.getId() + "," + entity.getEmail() + "," + entity.getPassword() + "," + entity.getRole().name();
    }

    
    protected User lineToEntity(String line) {
        if (line == null) return null;
        line = line.trim();
        if (line.isEmpty()) return null;

        
        String[] parts = line.split(",", 4);
        if (parts.length < 3) {
            System.err.println("Invalid user line: " + line);
            return null;
        }

        try {
            Long id = Long.parseLong(parts[0].trim());
            String email = parts[1].trim();
            String password = parts[2].trim();
            Role role = Role.ROLE_USER;
            if (parts.length >= 4 && parts[3] != null && !parts[3].trim().isEmpty()) {
                role = Role.fromString(parts[3].trim());
            }
            return new User(id, email, password, role);
        } catch (Exception e) {
            System.err.println("Failed parse user line: " + line + " -> " + e.getMessage());
            return null;
        }
    }

    
    protected Long getId(User entity) { return entity.getId(); }

    protected void setId(User entity, Long id) { entity.setId(id); }
}
