package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import clase.Partido;
import clase.Rival;
import jdbc.GestorBD;
import util.GestorFotos;
import clase.LocalizacionPartido;
import java.awt.Color;
import java.awt.Dimension;
import util.Estilo;

// Formulario para añadir y modificar partidos
public class VentanaPartido extends JDialog {

    private static final long serialVersionUID = 1L;

    // Componentes del formulario
    private JComboBox<Rival> cmbRival;
    private JLabel lblLogoRival;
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
            // se busca su rival en el combo por el id
            for (int i = 0; i < cmbRival.getItemCount(); i++) {
                if (cmbRival.getItemAt(i).getId() == partido.getRival().getId()) {
                    cmbRival.setSelectedIndex(i);
                }
            }
            txtFecha.setText(partido.getFecha().toString());
            cmbLocalizacion.setSelectedItem(partido.getLocalizacion());
        }
        actualizarLogo();

        // Cerramos unicamente el formulario, no toda la aplicacion
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // Colores y fuentes como VentanaInicio 
        Estilo.aplicar(getContentPane());

        // Ajustamos el tamaño de la ventana a sus componentes
        pack();

        // Centramos el formulario respecto a la ventana principal
        setLocationRelativeTo(padre);
    }

    // CREAR LOS COMPONENTES DEL FORMULARIO
    private void crearComponentes() {
    	// Panel de fondo
        JPanel campos = new JPanel(new GridLayout(4, 2, 10, 10));
        campos.setBorder(new EmptyBorder(15, 15, 15, 15));

        // combo con los rivales de la bd
        cmbRival = new JComboBox<>();
        for (Rival r : GestorBD.cargarRivales()) {
            cmbRival.addItem(r);
        }
        cmbRival.addActionListener(e -> actualizarLogo());

        // Creamos los campos de texto
        txtFecha = new JTextField(20);

        // ComboBox LOCAL/VISITANTE
        cmbLocalizacion = new JComboBox<>(LocalizacionPartido.values());

        // Añadimos los campos y sus etiquetas al panel
        campos.add(new JLabel("Rival:"));
        campos.add(cmbRival);

        // debajo del combo, los botones para crear o editar el rival
        JPanel botonesRival = new JPanel(new GridLayout(1, 2, 5, 0));
        JButton btnNuevoRival = new JButton("Nuevo rival");
        JButton btnEditarRival = new JButton("Editar rival");
        botonesRival.add(btnNuevoRival);
        botonesRival.add(btnEditarRival);
        campos.add(new JLabel(""));
        campos.add(botonesRival);

        btnNuevoRival.addActionListener(e -> nuevoRival());
        btnEditarRival.addActionListener(e -> editarRival());

        campos.add(new JLabel("Fecha (aaaa-mm-dd):"));
        campos.add(txtFecha);

        campos.add(new JLabel("Localización:"));
        campos.add(cmbLocalizacion);

        // Colocamos los campos en el centro de la ventana
        add(campos, BorderLayout.CENTER);

        // a la izquierda el logo del rival elegido
        JPanel panelLogo = new JPanel(new BorderLayout());
        panelLogo.setBorder(new EmptyBorder(15, 15, 15, 0));

        lblLogoRival = new JLabel("", JLabel.CENTER);
        lblLogoRival.setPreferredSize(new Dimension(90, 90));
        lblLogoRival.setBorder(BorderFactory.createLineBorder(Color.GRAY));

        panelLogo.add(lblLogoRival, BorderLayout.NORTH);
        add(panelLogo, BorderLayout.WEST);

        // Creamos el panel inferior con los botones
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton btnGuardar = new JButton("Guardar");
        JButton btnCancelar = new JButton("Cancelar");
        Estilo.botonSecundario(btnCancelar); // botón secundario: blanco con borde azul

        botones.add(btnGuardar);
        botones.add(btnCancelar);

        add(botones, BorderLayout.SOUTH);

        // Acciones de los botones
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
    }

    // VALIDAR Y GUARDAR LOS DATOS DEL FORMULARIO
    private void guardar() {

        // Obtenemos el rival elegido en el combo
        Rival rival = (Rival) cmbRival.getSelectedItem();

        // Comprobamos que haya un rival elegido
        if (rival == null) {
            JOptionPane.showMessageDialog(this,
                    "Añade primero un rival con el botón \"Nuevo rival\".",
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

    // crea un rival nuevo, lo guarda en la bd y lo deja elegido
    private void nuevoRival() {
        VentanaRival ventana = new VentanaRival(this, null);
        ventana.setVisible(true);

        Rival nuevo = ventana.getResultado();
        if (nuevo == null || existeRival(nuevo)) {
            return;
        }
        if (GestorBD.insertarRival(nuevo)) {
            cmbRival.addItem(nuevo);
            cmbRival.setSelectedItem(nuevo);
        } else {
            mostrarErrorBD("guardar el rival");
        }
    }

    // cambia el nombre o el logo del rival elegido
    private void editarRival() {
        Rival seleccionado = (Rival) cmbRival.getSelectedItem();
        if (seleccionado == null) {
            JOptionPane.showMessageDialog(this, "No hay ningún rival elegido.", "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        VentanaRival ventana = new VentanaRival(this, seleccionado);
        ventana.setVisible(true);

        Rival modificado = ventana.getResultado(); // tiene el mismo id
        if (modificado == null || existeRival(modificado)) {
            return;
        }
        if (GestorBD.actualizarRival(modificado)) {
            seleccionado.setNombre(modificado.getNombre());
            seleccionado.setRutaLogo(modificado.getRutaLogo());
            cmbRival.repaint();
            actualizarLogo();
        } else {
            mostrarErrorBD("modificar el rival");
        }
    }

    // avisa si ya hay otro rival con ese nombre
    private boolean existeRival(Rival rival) {
        for (int i = 0; i < cmbRival.getItemCount(); i++) {
            Rival r = cmbRival.getItemAt(i);
            if (r.getId() != rival.getId() && r.getNombre().equalsIgnoreCase(rival.getNombre())) {
                JOptionPane.showMessageDialog(this, "Ya existe un rival llamado " + r.getNombre() + ".",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return true;
            }
        }
        return false;
    }

    private void actualizarLogo() {
        Rival rival = (Rival) cmbRival.getSelectedItem();
        lblLogoRival.setIcon(GestorFotos.cargarLogo(rival == null ? null : rival.getRutaLogo(), 80));
    }

    private void mostrarErrorBD(String accion) {
        JOptionPane.showMessageDialog(this, "No se ha podido " + accion + " en la base de datos.", "Error",
                JOptionPane.ERROR_MESSAGE);
    }

    // DEVOLVER EL PARTIDO CREADO O MODIFICADO
    public Partido getResultado() {
        return resultado;
    }
}
