package model.manager;

public class KaryawanAccount {
    private String id;
    private String nama;
    private String username;
    private String password;
    private String role; // KASIR, BARISTA, MANAGER
    private boolean active = true;

    public KaryawanAccount() {
    }

    public KaryawanAccount(String id, String nama, String username, String role, boolean active) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.role = role;
        this.active = active;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}