public class User {
    private Long id;
    private String email;
    private String password;
    private Role role;

    public User() {}

    public User(Long id, String email, String password, Role role) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role == null ? Role.ROLE_USER : role;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role == null ? Role.ROLE_USER : role; }
    public void setRole(Role role) { this.role = role; }

    
    public String toString() {
        return id + "," + email + "," + password + "," + (role == null ? Role.ROLE_USER.name() : role.name());
    }
}
