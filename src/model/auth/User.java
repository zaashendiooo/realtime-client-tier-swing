package model.auth;

/**
 * Model akun pengguna yang terautentikasi di ComPOS.
 */
public class User {

    private String id;
    private String nama;
    private String username;
    private Role role;

    public User() {
    }

    public User(String id, String nama, String username, Role role) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    /**
     * Menghasilkan 2 huruf inisial nama untuk avatar profil di Topbar.
     */
    public String getInitials() {
        if (nama == null || nama.trim().isEmpty()) {
            return "U";
        }
        String[] parts = nama.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
    }
}
