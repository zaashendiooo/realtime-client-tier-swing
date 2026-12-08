package common.session;

import model.auth.Role;
import model.auth.User;

/**
 * Penyimpan sesi pengguna aktif pada Client-Tier ComPOS.
 * Default awal diisi akun Kasir (Neza Shendio Nugraha) agar Frame Utama langsung siap pakai.
 */
public final class UserSession {

    private static User currentUser = new User("1", "Neza Shendio Nugraha", "kasir", Role.KASIR);

    private UserSession() {
    }

    public static synchronized User getCurrentUser() {
        if (currentUser == null) {
            currentUser = new User("1", "Neza Shendio Nugraha", "kasir", Role.KASIR);
        }
        return currentUser;
    }

    public static synchronized void login(User user) {
        if (user != null) {
            currentUser = user;
        }
    }

    public static synchronized void logout() {
        currentUser = null;
    }

    public static synchronized boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Mengubah peran preview aktif dari header.
     */
    public static synchronized void switchPreviewRole(Role role) {
        if (role == null) {
            return;
        }
        switch (role) {
            case BARISTA:
                currentUser = new User("2", "Yasyfa' Sayyidul Awwal Al Mubin", "barista", Role.BARISTA);
                break;
            case MANAGER:
                currentUser = new User("3", "Naufal Nur Adli Hidayat", "manager", Role.MANAGER);
                break;
            case KASIR:
            default:
                currentUser = new User("1", "Neza Shendio Nugraha", "kasir", Role.KASIR);
                break;
        }
    }
}
