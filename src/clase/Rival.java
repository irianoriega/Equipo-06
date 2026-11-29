package clase;

public class Rival {
	private int id;
	private String nombre;
	private String rutaLogo; // archivo en resources/images, null si no tiene logo

	public Rival(int id, String nombre, String rutaLogo) {
		this.id = id;
		this.nombre = nombre;
		this.rutaLogo = rutaLogo;
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getRutaLogo() {
		return rutaLogo;
	}

	public void setRutaLogo(String rutaLogo) {
		this.rutaLogo = rutaLogo;
	}

	// el combo y la tabla del calendario muestran el nombre
	@Override
	public String toString() {
		return nombre;
	}
}
