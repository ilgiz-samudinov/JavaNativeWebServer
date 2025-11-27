public enum Role {
    ROLE_USER,
    ROLE_SELLER;

    public static Role fromString(String s) {
        if (s == null) return ROLE_USER;
        try {
            return Role.valueOf(s.trim());
        } catch (Exception e) {
            return ROLE_USER;
        }
    }
}
