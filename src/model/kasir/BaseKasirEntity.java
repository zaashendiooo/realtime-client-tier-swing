package model.kasir;

public abstract class BaseKasirEntity {
    protected BaseKasirEntity() {
    }

    public abstract String getEntityIdentifier();

    public abstract String getRingkasanInfo();

    public abstract boolean isValid();

    @Override
    public String toString() {
        return getRingkasanInfo();
    }
}
