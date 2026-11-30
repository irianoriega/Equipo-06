package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import clase.Jugador;
import clase.Lesion;
import util.Estilo;


// ventana para registrar una lesion nueva o modificar una que ya existe
//recibe la lista de jugadores desponibles y despues getResultado() devuelve la lesion creada o null si se cancela.


public class VentanaLesion extends JDialog {

	private static final long serialVersionUID = 1L;

	private List<Jugador> candidatos;

	private JComboBox<String> cmbJugador;
	private JTextField txtTipo;
	private JTextField txtFechaRecuperacion;
	private JTextField txtObservaciones;

	private Lesion resultado = null;
	// id y fecha de inicio de la lesion que se modifica (0 y hoy si es nueva)
	private int idOriginal = 0;
	private LocalDate fechaInicio = LocalDate.now();

	public VentanaLesion(JFrame padre, List<Jugador> candidatos) {
		this(padre, candidatos, null);
	}

	// con lesion != null es para modificarla
	public VentanaLesion(JFrame padre, List<Jugador> candidatos, Lesion lesion) {

		super(padre, lesion == null ? "Registrar lesión" : "Modificar lesión", true);
		// padre = ventana a la que pertenece
		// true = ventana modal (bloquea la de atrás hasta que se cierra)
		this.candidatos = candidatos;

		crearComponentes();

		// si se modifica, se rellenan los campos con sus datos
		if (lesion != null) {
			idOriginal = lesion.getId();
			fechaInicio = lesion.getFechaInicio();
			txtTipo.setText(lesion.getTipoLesion());
			if (lesion.getFechaEstimadaRecuperacion() != null) {
				txtFechaRecuperacion.setText(lesion.getFechaEstimadaRecuperacion().toString());
			}
			txtObservaciones.setText(lesion.getObservaciones());
		}

		Estilo.aplicar(getContentPane()); // colores y fuentes como VentanaInicio 
		pack();
		setLocationRelativeTo(padre);
	}

	private void crearComponentes() {
		setLayout(new BorderLayout());

		JPanel panelForm = new JPanel(new GridLayout(4, 2, 5, 8));
		panelForm.setBorder(new EmptyBorder(15, 20, 10, 20));

		cmbJugador = new JComboBox<>();
		for (Jugador j : candidatos) {
			cmbJugador.addItem("#" + j.getDorsal() + " - " + j.getNombreCompleto());
		}
		txtTipo = new JTextField(20);
		txtFechaRecuperacion = new JTextField();
		txtObservaciones = new JTextField();

		panelForm.add(new JLabel("Jugador:"));
		panelForm.add(cmbJugador);
		panelForm.add(new JLabel("Tipo de lesión:"));
		panelForm.add(txtTipo);
		panelForm.add(new JLabel("Recuperación (AAAA-MM-DD):"));
		panelForm.add(txtFechaRecuperacion);
		panelForm.add(new JLabel("Observaciones:"));
		panelForm.add(txtObservaciones);
		add(panelForm, BorderLayout.CENTER);

		JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
		JButton btnGuardar = new JButton("Guardar");
		JButton btnCancelar = new JButton("Cancelar");
		Estilo.botonSecundario(btnCancelar); // botón secundario: blanco con borde azul
		panelBotones.add(btnGuardar);
		panelBotones.add(btnCancelar);
		add(panelBotones, BorderLayout.SOUTH);

		btnGuardar.addActionListener(e -> guardar());
		btnCancelar.addActionListener(e -> dispose());
	}

	private void guardar() {
		//el tipo de lesión es obligatorio
		String tipo = txtTipo.getText();
		if (tipo.isEmpty()) {
			JOptionPane.showMessageDialog(this, "Escribe el tipo de lesión.", "Error", JOptionPane.ERROR_MESSAGE);
			return;
		}

		//la fecha de recuperación es opcional, pero si se escribe tiene que ser válida
		LocalDate fechaRecuperacion = null;
		String textoFecha = txtFechaRecuperacion.getText();
		if (!textoFecha.isEmpty()) {
			try {
				fechaRecuperacion = LocalDate.parse(textoFecha);
			} catch (DateTimeParseException ex) {
				JOptionPane.showMessageDialog(this, "La fecha tiene que tener el formato AAAA-MM-DD (por ejemplo 2026-12-15).",
						"Error", JOptionPane.ERROR_MESSAGE);
				return;
			}
			if (fechaRecuperacion.isBefore(LocalDate.now())) {
				JOptionPane.showMessageDialog(this, "La fecha de recuperación no puede ser anterior a hoy.", "Error",
						JOptionPane.ERROR_MESSAGE);
				return;
			}
		}

		Jugador jugador = candidatos.get(cmbJugador.getSelectedIndex());
		resultado = new Lesion(idOriginal, jugador, tipo, fechaInicio, fechaRecuperacion, txtObservaciones.getText());
		dispose();
	}

	// Devuelve la lesión creada o modificada, o null si se ha cancelado.
	public Lesion getResultado() {
		return resultado;
	}
}



