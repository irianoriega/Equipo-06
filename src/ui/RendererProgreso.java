package ui;

import java.awt.Component;

import javax.swing.JProgressBar;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import util.Estilo;


public class RendererProgreso extends JProgressBar implements TableCellRenderer {

	private static final long serialVersionUID = 1L;

	public RendererProgreso() {
		setStringPainted(true); // el texto "3/5" se ve encima de la barra
		setForeground(Estilo.AZUL); // la barra se rellena en azul, como el resto de la aplicación
	}

	@Override
	public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
			boolean hasFocus, int row, int column) {
		int hechos = 0;
		int total = 0;
		String texto = value == null ? "" : value.toString();

		// separar "x/y" en los dos numeros
		String[] partes = texto.split("/");
		if (partes.length == 2) {
			try {
				hechos = Integer.parseInt(partes[0].trim());
				total = Integer.parseInt(partes[1].trim());
			} catch (NumberFormatException e) {
				// si no son numeros la barra se queda vacia
			}
		}

		setMaximum(Math.max(total, 1)); // para no dividir entre 0 si no hay entrenamientos
		setValue(hechos);
		setString(texto);
		return this;
	}
}
