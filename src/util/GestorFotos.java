package util;

import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import javax.swing.ImageIcon;

public class GestorFotos {

	// La imagen que sale cuando no la especificas. Está en el paquete util, al lado de esta clase,
	// y se lee con getResource() para que funcione igual desde Eclipse que desde dentro del .jar
	private static final String RUTA_PLACEHOLDER = "player.png";
	// Las fotos que importamos van fuera del .jar, porque el programa tiene que poder escribirlas
	private static final String CARPETA_FOTOS = "resources/images";

	public static String guardarFoto(File archivoOrigen) throws IOException {
		File carpetaDestino = new File(CARPETA_FOTOS);
		if (!carpetaDestino.exists()) {
			carpetaDestino.mkdirs();
		}

		String nombreUnico = System.currentTimeMillis() + "_" + archivoOrigen.getName();
		File archivoDestino = new File(carpetaDestino, nombreUnico);

		Files.copy(archivoOrigen.toPath(), archivoDestino.toPath(), StandardCopyOption.REPLACE_EXISTING);
		return nombreUnico;
	}

	public static ImageIcon cargarIcono(String nombreArchivo, int ancho, int alto) {
		ImageIcon icono = null;

		if (nombreArchivo != null && !nombreArchivo.trim().isEmpty()) {
			File archivoFoto = new File(CARPETA_FOTOS, nombreArchivo);
			if (archivoFoto.exists()) {
				icono = new ImageIcon(archivoFoto.getAbsolutePath());
			}
		}

		if (icono == null || icono.getIconWidth() <= 0) {
			URL urlPlaceholder = GestorFotos.class.getResource(RUTA_PLACEHOLDER);
			if (urlPlaceholder != null) {
				icono = new ImageIcon(urlPlaceholder);
			} else {
				return null;
			}
		}

		Image imgEscalada = icono.getImage().getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
		return new ImageIcon(imgEscalada);
	}
}