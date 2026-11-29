package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import clase.Partido;
import clase.LocalizacionPartido;

// Formulario para añadir y modificar partidos
public class VentanaPartido extends JDialog {

    private static final long serialVersionUID = 1L;

    // Componentes del formulario
    private JTextField txtRival;
    private JTextField txtFecha;
    private JComboBox<LocalizacionPartido> cmbLocalizacion;

    // Partido que devolveremos cuando el usuario pulse Guardar
    private Partido resultado = null;

    // ID del partido que estamos modificando
    // Si es nuevo, sera 0 hasta que la BD le asigne uno
    private int idOriginal = 0;

    // CONSTRUCTOR DE LA VENTANA
    public VentanaPartido(JFrame padre, Partido partido) {

        // Impedimos interactuar con la ventana principal mientras el formulario este abierto
        super(padre, true);

        // Elegimos el titulo dependiendo de la accion
        setTitle(partido == null ? "Añadir partido" : "Modificar partido");

        // Creamos los componentes del formulario
        crearComponentes();

        if (partido == null) {

            // Si es un partido nuevo, dejamos el campo de la fecha vacio
            txtFecha.setText("");

        } else {

            // Si estamos modificando un partido, cargamos sus datos
            idOriginal = partido.getId();
            txtRival.setText(partido.getRival());
            txtFecha.setText(partido.getFecha().toString());
            cmbLocalizacion.setSelectedItem(partido.getLocalizacion());
        }

        // Cerramos unicamente el formulario, no toda la aplicacion
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // Ajustamos el tamaño de la ventana a sus componentes
        pack();

        // Centramos el formulario respecto a la ventana principal
        setLocationRelativeTo(padre);
    }

    // CREAR LOS COMPONENTES DEL FORMULARIO
    private void crearComponentes() {
    	// Panel de fondo
        JPanel campos = new JPanel(new GridLayout(3, 2, 10, 10));
        campos.setBorder(new EmptyBorder(15, 15, 15, 15));

        // Creamos los campos de texto
        txtRival = new JTextField(20);
        txtFecha = new JTextField(20);

        // ComboBox LOCAL/VISITANTE
        cmbLocalizacion = new JComboBox<>(LocalizacionPartido.values());

        // Añadimos los campos y sus etiquetas al panel
        campos.add(new JLabel("Rival:"));
        campos.add(txtRival);

        campos.add(new JLabel("Fecha (aaaa-mm-dd):"));
        campos.add(txtFecha);

        campos.add(new JLabel("Localización:"));
        campos.add(cmbLocalizacion);

        // Colocamos los campos en el centro de la ventana
        add(campos, BorderLayout.CENTER);

        // Creamos el panel inferior con los botones
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton btnGuardar = new JButton("Guardar");
        JButton btnCancelar = new JButton("Cancelar");

        botones.add(btnGuardar);
        botones.add(btnCancelar);

        add(botones, BorderLayout.SOUTH);

        // Acciones de los botones
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
    }

    // VALIDAR Y GUARDAR LOS DATOS DEL FORMULARIO
    private void guardar() {

        // Obtenemos el nombre del rival eliminando espacios innecesarios
        String rival = txtRival.getText().trim();

        // Comprobamos que el nombre del rival no esté vacío
        if (rival.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Introduce el nombre del rival.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Comprobamos que la fecha introducida sea válida
        LocalDate fecha;

        try {
            fecha = LocalDate.parse(txtFecha.getText().trim());

        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this,
                    "Introduce una fecha válida (aaaa-mm-dd).",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Obtenemos la localización seleccionada
        LocalizacionPartido localizacion = (LocalizacionPartido) cmbLocalizacion.getSelectedItem();

        // Creamos el objeto Partido con los datos del formulario
        resultado = new Partido(idOriginal, rival, fecha, localizacion);

        // Cerramos el formulario
        dispose();
    }

    // DEVOLVER EL PARTIDO CREADO O MODIFICADO
    public Partido getResultado() {
        return resultado;
    }
}
