package model.manager;

/**
 * Model akun karyawan/pengguna pada Modul Manager.
 * Mewarisi {@link BaseManagerEntity} dan menerapkan enkapsulasi dengan validasi setter.
 */
public class KaryawanAccount extends BaseManagerEntity {

    private String nama;
    private String username;
    private String password;
    private String role; // KASIR, BARISTA, MANAGER
    private boolean active = true;

    public KaryawanAccount() {
        super();
    }

    public KaryawanAccount(String id, String nama, String username, String role, boolean active) {
        super(id);
        setNama(nama);
        setUsername(username);
        setRole(role);
        setActive(active);
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lengkap tidak boleh kosong.");
        }
        this.nama = nama.trim();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username tidak boleh kosong.");
        }
        this.username = username.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password == null ? "" : password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        if (role == null || role.trim().isEmpty()) {
            throw new IllegalArgumentException("Role pengguna tidak boleh kosong.");
        }
        String normalized = role.trim().toUpperCase();
        if (!"KASIR".equals(normalized) && !"BARISTA".equals(normalized) && !"MANAGER".equals(normalized)) {
            throw new IllegalArgumentException("Role tidak valid: " + role + ". Harus KASIR, BARISTA, atau MANAGER.");
        }
        this.role = normalized;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String getRingkasanInfo() {
        String safeNama = nama != null ? nama : "-";
        String safeUser = username != null ? username : "-";
        String safeRole = role != null ? role : "-";
        return safeNama + " (@" + safeUser + ") [" + safeRole + " - " + (active ? "Aktif" : "Nonaktif") + "]";
    }

    @Override
    public boolean isValid() {
        return nama != null && !nama.isBlank()
                && username != null && !username.isBlank()
                && role != null && !role.isBlank();
    }
}
