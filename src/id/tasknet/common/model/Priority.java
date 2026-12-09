package id.tasknet.common.model;

public enum Priority {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Tinggi"),
    URGENT("Urgent");

    private final String label;

    Priority(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
