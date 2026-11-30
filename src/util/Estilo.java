package util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.JTableHeader;

// Aquí están los colores, fuentes y el aspecto común de TODAS las ventanas de HoopsManager.
public class Estilo {

	// COLORES
	public static final Color AZUL = new Color(25, 118, 210);              // color principal (botones, títulos)
	public static final Color FONDO_LATERAL = new Color(240, 242, 245);    // gris muy claro (barra lateral, pestañas)
	public static final Color BORDE_TARJETA = new Color(210, 214, 220);    // líneas y bordes
	public static final Color TARJETA_RESALTADA = new Color(232, 240, 254); // azul muy claro (selección, ratón encima)
	public static final Color TEXTO_GRIS = Color.GRAY;                     // subtítulos y descripciones
	public static final Color BLANCO = Color.WHITE;                        // fondo de los paneles

	// FUENTES
	public static final String FUENTE = "Arial";
	public static final Font FUENTE_NORMAL = new Font(FUENTE, Font.PLAIN, 13);
	public static final Font FUENTE_NEGRITA = new Font(FUENTE, Font.BOLD, 13);
	public static final Font FUENTE_TITULO = new Font(FUENTE, Font.BOLD, 22);

	// APLICAR EL ESTILO A UNA VENTANA ENTERA
	// Recorre todos los componentes de la ventana (y los que hay dentro de cada panel)
	// y a cada uno le pone los colores y la fuente que le tocan según su tipo.
	// Se llama al final del constructor de cada ventana: Estilo.aplicar(getContentPane());
	public static void aplicar(Container contenedor) {
		for (Component c : contenedor.getComponents()) {

			if (c instanceof JButton) {
				estiloBoton((JButton) c);
			} else if (c instanceof JTable) {
				estiloTabla((JTable) c);
			} else if (c instanceof JTabbedPane) {
				estiloPestanas((JTabbedPane) c);
			} else if (c instanceof JScrollPane) {
				JScrollPane scroll = (JScrollPane) c;
				scroll.getViewport().setBackground(BLANCO);
				scroll.setBorder(BorderFactory.createLineBorder(BORDE_TARJETA));
			} else if (c instanceof JTextField || c instanceof JTextArea) {
				((JComponent) c).setBorder(bordeCampo());
				c.setFont(FUENTE_NORMAL);
			} else if (c instanceof JComboBox || c instanceof JList) {
				c.setBackground(BLANCO);
				c.setFont(FUENTE_NORMAL);
			} else if (c instanceof JCheckBox || c instanceof JRadioButton) {
				c.setBackground(BLANCO);
				c.setFont(FUENTE_NORMAL);
			} else if (c instanceof JLabel) {
				estiloEtiqueta((JLabel) c);
			} else if (c instanceof JPanel) {
				c.setBackground(BLANCO);
			}

			//desde aqui se ha usado IA
			// Recuadros con título ("Próximo partido", "Datos del equipo"...): línea gris y título azul
			if (c instanceof JComponent && ((JComponent) c).getBorder() instanceof TitledBorder) {
				TitledBorder borde = (TitledBorder) ((JComponent) c).getBorder();
				borde.setBorder(BorderFactory.createLineBorder(BORDE_TARJETA));
				borde.setTitleColor(AZUL);
				borde.setTitleFont(FUENTE_NEGRITA);
			}// hasta aqui

			// Si el componente tiene otros dentro (un panel, un scroll, unas pestañas...),
			// volvemos a llamar a este mismo método con él: es un método RECURSIVO.
			
			if (c instanceof Container && !(c instanceof JComboBox) && !(c instanceof JScrollBar)) {
				aplicar((Container) c);
			}
		}
	}

	// BOTÓN PRINCIPAL: 
	public static void estiloBoton(JButton boton) {
		if (BLANCO.equals(boton.getBackground())) {
			return; // es un botón secundario (ver botonSecundario): no lo cambiamos
		}
		boton.setBackground(AZUL);
		boton.setForeground(BLANCO);
		boton.setFont(FUENTE_NEGRITA);
		boton.setFocusPainted(false); 
		boton.setBorder(new EmptyBorder(6, 14, 6, 14));
		boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	// BOTÓN SECUNDARIO: para Cancelar, Cerrar, Deshacer

	public static void botonSecundario(JButton boton) {
		boton.setBackground(BLANCO);
		boton.setForeground(AZUL);
		boton.setFont(FUENTE_NEGRITA);
		boton.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(AZUL), new EmptyBorder(5, 13, 5, 13)));
		boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	// TABLA: cabecera azul con texto blanco y fila seleccionada en azul claro
	public static void estiloTabla(JTable tabla) {
		tabla.setFont(FUENTE_NORMAL);
		tabla.setBackground(BLANCO);
		tabla.setGridColor(BORDE_TARJETA);
		tabla.setSelectionBackground(TARJETA_RESALTADA);
		tabla.setSelectionForeground(Color.BLACK);
		
		JTableHeader cabecera = tabla.getTableHeader();
		cabecera.setBackground(AZUL);
		cabecera.setForeground(BLANCO);
		cabecera.setFont(FUENTE_NEGRITA);
	}

	// PESTAÑAS: 
	public static void estiloPestanas(JTabbedPane pestanas) {
		pestanas.setFont(FUENTE_NEGRITA);
		pestanas.setForeground(AZUL);
		pestanas.setBackground(FONDO_LATERAL);
	}

	// ETIQUETA: si tiene la fuente que pone Swing por defecto le cambiamos a nuestra fuente, si tiene una puesta aposta la dejamos
	public static void estiloEtiqueta(JLabel etiqueta) {
		if (etiqueta.getFont() instanceof FontUIResource) {
			etiqueta.setFont(FUENTE_NORMAL);
		}
	}

	// Borde de los campos de texto
	private static Border bordeCampo() {
		return BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(BORDE_TARJETA), new EmptyBorder(3, 5, 3, 5));
	}

	// CABECERA (título + subtítulo)
	public static JPanel crearCabecera(String titulo, String subtitulo) {
		JPanel cabecera = new JPanel(new GridLayout(2, 1));
		cabecera.setOpaque(false);
		cabecera.setBorder(new EmptyBorder(0, 10, 0, 10));

		JLabel lblTitulo = new JLabel(titulo);
		lblTitulo.setFont(FUENTE_TITULO);
		lblTitulo.setForeground(AZUL);

		JLabel lblSubtitulo = new JLabel(subtitulo);
		lblSubtitulo.setFont(FUENTE_NORMAL);
		lblSubtitulo.setForeground(TEXTO_GRIS);

		cabecera.add(lblTitulo);
		cabecera.add(lblSubtitulo);
		return cabecera;
	}

	// PANEL CON CABECERA
	
	public static JPanel conCabecera(String titulo, String subtitulo, JPanel contenido) {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBackground(BLANCO);
		panel.setBorder(new EmptyBorder(12, 2, 0, 2)); 
		panel.add(crearCabecera(titulo, subtitulo), BorderLayout.NORTH);
		panel.add(contenido, BorderLayout.CENTER);
		return panel;
	}
}