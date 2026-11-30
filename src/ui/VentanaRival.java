package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import clase.Rival;
import util.GestorFotos;
import util.Estilo;

// formulario para crear un rival o cambiar su nombre y su logo
public class VentanaRival extends JDialog {

	private static final long serialVersionUID = 1L;

	private JTextField txtNombre;
	private JLabel lblLogo;
	private String rutaLogoActual = null;

	private Rival resultado = null;
	// id del rival que se modifica (0 si es nuevo)
	private int idOriginal = 0;

	public VentanaRival(JDialog padre, Rival rival) {
		super(padre, true);
		setTitle(rival == null ? "Nuevo rival" : "Editar rival");

		crearComponentes();

		if (rival != null) {
			idOriginal = rival.getId();
			rutaLogoActual = rival.getRutaLogo();
			txtNombre.setText(rival.getNombre());
		}
		lblLogo.setIcon(GestorFotos.cargarLogo(rutaLogoActual, 100));

		Estilo.aplicar(getContentPane()); // colores y fuentes como VentanaInicio
		pack();
		setLocationRelativeTo(padre);
	}

	private void crearComponentes() {
		setLayout(new BorderLayout());

		// logo
		JPanel panelLogo = new JPanel(new BorderLayout(5, 5));
		panelLogo.setBorder(new EmptyBorder(10, 15, 10, 0));

		lblLogo = new JLabel("", JLabel.CENTER);
		lblLogo.setPreferredSize(new Dimension(110, 110));
		lblLogo.setBorder(BorderFactory.createLineBorder(Color.GRAY));

		JButton btnLogo = new JButton("Seleccionar logo");
		btnLogo.addActionListener(e -> seleccionarLogo());

		panelLogo.add(lblLogo, BorderLayout.CENTER);
		panelLogo.add(btnLogo, BorderLayout.SOUTH);
		add(panelLogo, BorderLayout.WEST);

		// nombre
		JPanel panelForm = new JPanel(new GridLayout(1, 2, 5, 8));
		panelForm.setBorder(new EmptyBorder(10, 15, 10, 15));
		txtNombre = new JTextField(18);
		panelForm.add(new JLabel("Nombre:"));
		panelForm.add(txtNombre);

		JPanel centro = new JPanel(new BorderLayout());
		centro.add(panelForm, BorderLayout.NORTH);
		add(centro, BorderLayout.CENTER);

		// botones
		JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		JButton btnGuardar = new JButton("Guardar");
		JButton btnCancelar = new JButton("Cancelar");
		Estilo.botonSecundario(btnCancelar); // botón secundario: blanco con borde azul
		panelBotones.add(btnGuardar);
		panelBotones.add(btnCancelar);
		add(panelBotones, BorderLayout.SOUTH);

		btnGuardar.addActionListener(e -> guardar());
		btnCancelar.addActionListener(e -> dispose());
	}

	// igual que la foto del jugador: se copia a resources/images
	private void seleccionarLogo() {
		JFileChooser selector = new JFileChooser();
		selector.setFileFilter(new FileNameExtensionFilter("Imágenes (JPG, PNG)", "jpg", "jpeg", "png"));

		if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			try {
				File archivoElegido = selector.getSelectedFile();
				rutaLogoActual = GestorFotos.guardarFoto(archivoElegido);
				lblLogo.setIcon(GestorFotos.cargarLogo(rutaLogoActual, 100));
			} catch (IOException ex) {
				JOptionPane.showMessageDialog(this, "No se pudo guardar la imagen.", "Error",
						JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	private void guardar() {
		String nombre = txtNombre.getText().trim();
		if (nombre.isEmpty()) {
			JOptionPane.showMessageDialog(this, "El nombre no puede estar vacío.", "Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		resultado = new Rival(idOriginal, nombre, rutaLogoActual);
		dispose();
	}

	public Rival getResultado() {
		return resultado;
	}
}
