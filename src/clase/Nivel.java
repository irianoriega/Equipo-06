package clase;

public enum Nivel {
	ESCOLAR("Escolar"),
	LOCAL("Local"),
	PROVINCIAL("Provincial"),
	AUTONOMICO("Autonómico"),
	NACIONAL("Nacional"),
	PROFESIONAL("Profesional"),
	RECREATIVO("Recreativo"),
	OTRO("Otro");
	
    private final String displayName;

    Nivel(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
