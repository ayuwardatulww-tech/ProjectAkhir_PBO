package id.ac.polinema.frontend;

public final class LoginSession {
    private static String username;

    private LoginSession() {
    }

    public static void login(String username) {
        LoginSession.username = username;
    }

    public static void logout() {
        username = null;
    }

    public static boolean isAuthenticated() {
        return username != null && !username.trim().isEmpty();
    }

    public static String getUsername() {
        return username;
    }
    
}
