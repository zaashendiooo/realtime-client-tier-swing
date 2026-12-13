package model.manager;

/**
 * Kelas dasar abstrak untuk seluruh entitas/model pada Modul Manager.
 * Menerapkan Abstraction, Inheritance, dan Encapsulation atas atribut id
 * serta kontrak polimorfik ringkasan dan validasi entitas.
 */
public abstract class BaseManagerEntity {

    protected String id;

    protected BaseManagerEntity() {
    }

    protected BaseManagerEntity(String id) {
        setId(id);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id.trim() : null;
    }

    /**
     * Mengembalikan ringkasan informasi entitas untuk kebutuhan log/tampilan.
     */
    public abstract String getRingkasanInfo();

    /**
     * Memvalidasi kelayakan state entitas sebelum diproses lebih lanjut.
     */
    public abstract boolean isValid();

    @Override
    public String toString() {
        return getRingkasanInfo();
    }
}
