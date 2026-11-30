package ui;
 
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
 
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import clase.Categoria;
import clase.Entrenamiento;
import clase.Equipo;
import clase.EstadoJugador;
import clase.Jugador;
import clase.Lesion;
import clase.Nivel;
import clase.Partido;
import clase.Posicion;
import clase.Rival;
import hilos.AltaAutomatica;
import jdbc.GestorBD;
import util.GestorFotos;

import javax.swing.BorderFactory;
import util.Estilo;

public class VentanaDashboard extends JFrame {

	private static final long serialVersionUID = 1L;
	// tamaño de los logos de proximo partido
	private static final int TAM_LOGO_INICIO = 120;
 
	private List<Jugador> jugadores;
	private List<Partido> partidos;
	private Equipo equipo;
	private List<Entrenamiento> entrenamientos;
	
	// Pestañas (es atributo para poder elegir la pestaña desde VentanaInicio)
	private JTabbedPane pestanas;
	 
	// Inicio
	private JLabel lblPartidoEquipos;
	private JLabel lblLogoEquipo;
	private JLabel lblLogoRival;
	private JLabel lblPartidoFecha;
	private JLabel lblPartidoLugar;
	private JLabel lblTotal;
	private JLabel lblDisponibles;
	private JLabel lblLesionados;
 
	// Roster
	private JTextField txtBuscar;
	private JComboBox<String> cmbPosicion;
	private JTable tabla;
	private DefaultTableModel modeloTabla;
	// Jugadores que se ven ahora mismo en la tabla (después de buscar/filtrar)
	private List<Jugador> jugadoresMostrados;
 
	// Calendario
	private DefaultTableModel modeloPartidos;
	private JTextField txtBuscarPartido;
	private JComboBox<String> cmbResultado;
	// partidos que se ven ahora en la tabla (despues de buscar/filtrar)
	private List<Partido> partidosMostrados;
	private JTable tablaPartidos;
	
	// Entrenamientos
	private DefaultTableModel modeloEntrenamientos;
	private JTable tablaEntrenamientos;
	
	// Estadísticas
	private PanelEstadisticas panelEstadisticas;

	// Enfermería
	private List<Lesion> lesiones;
	private DefaultTableModel modeloLesiones;
	private JTable tablaLesiones;
	private Thread hiloAltas;

	// Opciones
	private JTextField txtNombreEquipo;
	private JComboBox<Categoria> cmbCategoria;
	private JComboBox<Nivel> cmbNivel;
	private JTextField txtTemporada;
	private JLabel lblLogoOpciones;
	private String rutaLogoEquipo;

	public VentanaDashboard(List<Jugador> jugadores, List<Partido> partidos, Equipo equipo, List<Entrenamiento> entrenamientos) {
		super("HoopsManager - Equipo-06");
		this.jugadores = jugadores;
		this.partidos = partidos;
		this.jugadoresMostrados = new ArrayList<>();
		this.partidosMostrados = new ArrayList<>();
		this.partidos = partidos;
		this.equipo = equipo;
		this.entrenamientos = entrenamientos;
		// lesiones de la bd
		this.lesiones = GestorBD.cargarLesiones(jugadores);

		setDefaultCloseOperation(EXIT_ON_CLOSE);
		setSize(950, 650);
		setLocationRelativeTo(null); // centrada en la pantalla
 
		// Las pestañas
		pestanas = new JTabbedPane();
		
		pestanas.addTab("Inicio", Estilo.conCabecera("Resumen", "Próximo partido, líderes y estado de la plantilla", crearPanelInicio()));
		pestanas.addTab("Roster", Estilo.conCabecera("Plantilla", "Gestiona los jugadores", crearPanelRoster()));
		pestanas.addTab("Calendario", Estilo.conCabecera("Partidos", "Consulta y registra los partidos", crearPanelCalendario()));
		pestanas.addTab("Entrenamientos", Estilo.conCabecera("Entrenamientos", "Organiza las sesiones de entrenamiento", crearPanelEntrenamientos()));
		pestanas.addTab("Estadísticas", Estilo.conCabecera("Estadísticas", "Consulta el rendimiento del equipo", crearPanelEstadisticas()));
		pestanas.addTab("Enfermería", Estilo.conCabecera("Lesiones", "Controla el estado de los jugadores", crearPanelEnfermeria()));
		pestanas.addTab("Opciones", Estilo.conCabecera("Configuración", "Datos y logo del equipo", crearPanelOpciones()));

		add(pestanas);

		// Colores y fuentes como VentanaInicio 
		Estilo.aplicar(getContentPane());

		mostrarEquipo();
		actualizarTodo();

		// Hilo que da de alta automáticamente a los jugadores recuperados (cada 5 segundos)
		hiloAltas = new Thread(new AltaAutomatica(() -> comprobarAltas(), 5));
		hiloAltas.setDaemon(true);
		hiloAltas.start();

		// Al cerrar la ventana el hilo se detiene
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosed(WindowEvent e) {
				hiloAltas.interrupt();
			}
		});
	}
 
	/** Muestra la pestaña indicada (0 = Inicio, 1 = Roster, 2 = Calendario, ...). */
	public void seleccionarPestana(int indice) {
		pestanas.setSelectedIndex(indice);
	}

	// PESTAÑA INICIO
	private JPanel crearPanelInicio() {
		JPanel panel = new JPanel(new BorderLayout(10, 10));
		panel.setBorder(new EmptyBorder(15, 15, 15, 15));
 
		// (el título de la pestaña ahora lo pone Estilo.conCabecera en el constructor)
 
		JPanel centro = new JPanel(new GridLayout(1, 3, 10, 10));
 
		// Columna 1: próximo partido
		JPanel panelPartido = new JPanel(new BorderLayout(5, 5));
		panelPartido.setBorder(BorderFactory.createTitledBorder("Próximo partido"));

		// nuestro logo arriba, VS en medio y el del rival abajo, con el nombre debajo de cada logo
		JPanel panelLogos = new JPanel(new GridLayout(3, 1));
		lblLogoEquipo = crearLabelLogo();
		lblPartidoEquipos = new JLabel("", JLabel.CENTER);
		lblLogoRival = crearLabelLogo();
		panelLogos.add(lblLogoEquipo);
		panelLogos.add(lblPartidoEquipos);
		panelLogos.add(lblLogoRival);

		JPanel panelDatos = new JPanel(new GridLayout(2, 1));
		lblPartidoFecha = new JLabel("", JLabel.CENTER);
		lblPartidoLugar = new JLabel("", JLabel.CENTER);
		panelDatos.add(lblPartidoFecha);
		panelDatos.add(lblPartidoLugar);

		panelPartido.add(panelLogos, BorderLayout.CENTER);
		panelPartido.add(panelDatos, BorderLayout.SOUTH);
		centro.add(panelPartido);
 
		// Columna 2: líderes
		JPanel panelLideres = new JPanel(new GridLayout(3, 1));
		panelLideres.setBorder(BorderFactory.createTitledBorder("Líderes del equipo"));
		// TODO: calcular los líderes de verdad
		panelLideres.add(new JLabel("Líderes en puntos: -", JLabel.CENTER));
		panelLideres.add(new JLabel("Líderes en rebotes: -", JLabel.CENTER));
		panelLideres.add(new JLabel("Líderes en asistencias: -", JLabel.CENTER));
		centro.add(panelLideres);
 
		// Columna 3: resumen de la plantilla
		JPanel panelResumen = new JPanel(new GridLayout(3, 1));
		panelResumen.setBorder(BorderFactory.createTitledBorder("Resumen de la plantilla"));
		lblTotal = new JLabel("", JLabel.CENTER);
		lblDisponibles = new JLabel("", JLabel.CENTER);
		lblLesionados = new JLabel("", JLabel.CENTER);
		panelResumen.add(lblTotal);
		panelResumen.add(lblDisponibles);
		panelResumen.add(lblLesionados);
		centro.add(panelResumen);
 
		panel.add(centro, BorderLayout.CENTER);
		return panel;
	}
 
	// PESTAÑA ROSTER
	private JPanel crearPanelRoster() {
		JPanel panel = new JPanel(new BorderLayout(5, 5));
		panel.setBorder(new EmptyBorder(10, 10, 10, 10));
 
		// Arriba: buscador y filtro por posición
		JPanel panelArriba = new JPanel(new FlowLayout(FlowLayout.LEFT));
		panelArriba.add(new JLabel("Buscar (nombre o dorsal):"));
		txtBuscar = new JTextField(15);
		panelArriba.add(txtBuscar);

		JButton btnBuscar = new JButton("Buscar");
		panelArriba.add(btnBuscar);

		panelArriba.add(new JLabel("   Posición:"));
		cmbPosicion = new JComboBox<>();
		cmbPosicion.addItem("Todas");
		for (Posicion p : Posicion.values()) {
			cmbPosicion.addItem(p.toString());
		}
		panelArriba.add(cmbPosicion);

		panel.add(panelArriba, BorderLayout.NORTH);
 
		// Centro: tabla de jugadores
		String[] columnas = { "Dorsal", "Foto", "Nombre", "Posición", "Edad", "Altura (cm)", "Estado" };
		modeloTabla = new DefaultTableModel(columnas, 0) {
			private static final long serialVersionUID = 1L;
 
			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false; // la tabla es solo para ver, no se edita escribiendo en ella
			}
			
			@Override
			public Class<?> getColumnClass(int columna) {
				if (columna == 1) {
					return ImageIcon.class;
				}
				return super.getColumnClass(columna);
			}
		};
		
		tabla = new JTable(modeloTabla);
		tabla.setRowHeight(80);
		tabla.getColumnModel().getColumn(1).setPreferredWidth(90);
		tabla.getColumnModel().getColumn(1).setMaxWidth(100);
		
		panel.add(new JScrollPane(tabla), BorderLayout.CENTER);

		// Abajo: botones
		JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
		JButton btnAnadir = new JButton("Añadir");
		JButton btnModificar = new JButton("Modificar");
		JButton btnEliminar = new JButton("Eliminar");
		JButton btnVerFicha = new JButton("Ver ficha");
		panelBotones.add(btnAnadir);
		panelBotones.add(btnModificar);
		panelBotones.add(btnEliminar);
		panelBotones.add(btnVerFicha);
		panel.add(panelBotones, BorderLayout.SOUTH);

		// Eventos
		btnBuscar.addActionListener(e -> actualizarTabla());
		txtBuscar.addActionListener(e -> actualizarTabla()); // al pulsar Enter
		cmbPosicion.addActionListener(e -> actualizarTabla());
		btnAnadir.addActionListener(e -> anadirJugador());
		btnModificar.addActionListener(e -> modificarJugador());
		btnEliminar.addActionListener(e -> eliminarJugador());
		btnVerFicha.addActionListener(e -> verFicha());
 
		return panel;
	}
	
	//PESTAÑA CALENDARIO

	private JPanel crearPanelCalendario() {
		//panel principal (mismo margen que el roster)
		JPanel panel = new JPanel(new BorderLayout(5, 5));
		panel.setBorder(new EmptyBorder(10, 10, 10, 10));
		//creo la tabla
		String[] columnas = {"Fecha", "Rival", "Local/Visitante", "Resultado", "Estado"};
		//creo el modelo de tabla
		modeloPartidos = new DefaultTableModel(columnas, 0) {
			
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		//tabla partidos es una variable global, la utilizo en mi metodo
		tablaPartidos = new JTable(modeloPartidos);
		tablaPartidos.setRowHeight(28); // igual que enfermeria
		
		// Coloreamos la columna Estado dependiendo del resultado
		tablaPartidos.getColumnModel().getColumn(4).setCellRenderer(
		        new DefaultTableCellRenderer() {

		    private static final long serialVersionUID = 1L;

		    @Override
		    public Component getTableCellRendererComponent(
		            JTable table, Object value, boolean isSelected,
		            boolean hasFocus, int row, int column) {

		        // Obtenemos el componente que representa la celda
		        Component celda = super.getTableCellRendererComponent(
		                table, value, isSelected, hasFocus, row, column);

		        // Si el estado es Victoria, ponemos el texto en verde
		        if (!isSelected && "Victoria".equals(value)) {
		            celda.setForeground(new Color(0, 150, 0));

		        // Si el estado es Derrota, ponemos el texto en rojo
		        } else if (!isSelected && "Derrota".equals(value)) {
		            celda.setForeground(Color.RED);

		        // Para el resto de estados usamos el color normal
		        // Si la fila está seleccionada, respetamos su color
		        } else {
		            celda.setForeground(isSelected
		                    ? table.getSelectionForeground()
		                    : table.getForeground());
		        }

		        return celda;
		    }
		});
		
		// Creamos los NUEVOS botones de gestión de partidos
		JButton botonResultado = new JButton("Registrar resultado");
		JButton btnAnadirPartido = new JButton("Añadir partido");
		JButton btnModificarPartido = new JButton("Modificar");
		JButton btnEliminarPartido = new JButton("Eliminar");

		// Creamos un panel para colocar todos los botones juntos
		JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));

		// Añadimos los botones al panel
		panelBotones.add(btnAnadirPartido);
		panelBotones.add(btnModificarPartido);
		panelBotones.add(btnEliminarPartido);
		panelBotones.add(botonResultado);

		// Colocamos el panel de botones debajo de la tabla
		panel.add(panelBotones, BorderLayout.SOUTH);

		// arriba, buscador y filtro por resultado (como en el roster)
		JPanel panelBuscar = new JPanel(new FlowLayout(FlowLayout.LEFT));
		panelBuscar.add(new JLabel("Buscar (rival o fecha):"));
		txtBuscarPartido = new JTextField(15);
		panelBuscar.add(txtBuscarPartido);

		JButton btnBuscarPartido = new JButton("Buscar");
		panelBuscar.add(btnBuscarPartido);

		panelBuscar.add(new JLabel("   Resultado:"));
		cmbResultado = new JComboBox<>(new String[] { "Todos", "Victoria", "Derrota", "Empate", "Pendiente" });
		panelBuscar.add(cmbResultado);

		panel.add(panelBuscar, BorderLayout.NORTH);

		btnBuscarPartido.addActionListener(e -> actualizarPartidos());
		txtBuscarPartido.addActionListener(e -> actualizarPartidos()); // al pulsar Enter
		cmbResultado.addActionListener(e -> actualizarPartidos());

		// Asociamos cada botón con su método correspondiente
		btnAnadirPartido.addActionListener(e -> anadirPartido());
		btnModificarPartido.addActionListener(e -> modificarPartido());
		btnEliminarPartido.addActionListener(e -> eliminarPartido());
		
		//action listener para elegir el partido
		botonResultado.addActionListener(e -> {
			int fila = tablaPartidos.getSelectedRow();
			//por si no elegimos fila
			if (fila == -1) {
				JOptionPane.showMessageDialog(this, "Selecciona primero un partido");
				return;
			}
			
			//creo los datos que iran en la ventana de añadir los resultados
			//panel de la ventana
			JPanel panelResultado = new JPanel(new GridLayout(2,2));
			//textFields
			JTextField campoEquipo = new JTextField();
			JTextField campoRival = new JTextField();
			//añado los datos a la ventana
			panelResultado.add(new JLabel("Puntos de nuestro equipo: "));
			panelResultado.add(campoEquipo);
			panelResultado.add(new JLabel("Puntos del equipo rival: "));
			panelResultado.add(campoRival);
			
			//aqui creo el JOptionPane
			int opcion = JOptionPane.showConfirmDialog(
					this, 
					panelResultado, 
					"Registrar resultado", 
					JOptionPane.OK_CANCEL_OPTION
				);
			
			//si selecciono OK
			if (opcion == JOptionPane.OK_OPTION) {
				//hago un try/catch para que si pongo otra cosa que no sea un numero en el recuadro salte una ventana de error
				try {
					int puntosEquipo = Integer.parseInt(campoEquipo.getText());
					int puntosRival = Integer.parseInt(campoRival.getText());
					
					//tambien hago que los puntos no puedan ser negativos
					if (puntosEquipo < 0 || puntosRival < 0) {
				        JOptionPane.showMessageDialog(
				            this,
				            "Los puntos no pueden ser negativos.",
				            "Dato incorrecto",
				            JOptionPane.ERROR_MESSAGE
				        );
				        return;
				    }
					
					// Obtener el partido seleccionado
					Partido partido = partidosMostrados.get(fila);

					// Guardar el resultado en la base de datos
					if (!GestorBD.registrarResultado(
					        partido.getId(), puntosEquipo, puntosRival)) {

					    JOptionPane.showMessageDialog(
					            this,
					            "No se ha podido guardar el resultado.",
					            "Error",
					            JOptionPane.ERROR_MESSAGE
					    );

					    return;
					}

					// Actualizar el objeto Partido
					partido.registrarResultado(puntosEquipo, puntosRival);

					// Actualizar la tabla
					actualizarPartidos();
					
				} catch(NumberFormatException ex) {
					JOptionPane.showMessageDialog(
							this,
							"Los puntos deben ser numeros enteros.", 
							"Dato incorrecto",
							JOptionPane.ERROR_MESSAGE
						);
				}
			}
		});
		
		//le pongo scroll a la tabla
		JScrollPane scroll = new JScrollPane(tablaPartidos);
		
		panel.add(scroll, BorderLayout.CENTER);
		
		
		return panel;
	}
	
	// AÑADIR UN NUEVO PARTIDO
	private void anadirPartido() {

	    // Abrimos el formulario para crear un partido nuevo
	    VentanaPartido formulario = new VentanaPartido(this, null);
	    formulario.setVisible(true);
	    refrescarRivales();
	    actualizarPartidos();

	    // Obtenemos el partido creado en el formulario
	    Partido nuevo = formulario.getResultado();

	    // Si el usuario ha cancelado, no hacemos nada
	    if (nuevo == null) {
	        return;
	    }

	    // Guardamos el nuevo partido en la base de datos
	    if (GestorBD.insertarPartido(nuevo)) {
	        partidos.add(nuevo);
	        
	        // Actualizamos la tabla de partidos
	        actualizarPartidos();

	    } else {

	        // Mostramos un mensaje si ocurre algun error en la BD
	        mostrarErrorBD("guardar el partido");
	    }
	}
	
	// OBTENER EL PARTIDO SELECCIONADO EN LA TABLA
	private Partido getPartidoSeleccionado() {

	    // Obtenemos la fila seleccionada por el usuario
	    int fila = tablaPartidos.getSelectedRow();

	    // Comprobamos si se ha seleccionado algun partido
	    if (fila == -1) {

	        JOptionPane.showMessageDialog(this,
	                "Selecciona primero un partido de la tabla.",
	                "Aviso", JOptionPane.WARNING_MESSAGE);

	        return null;
	    }

	    // Devolvemos el partido correspondiente a la fila seleccionada
	    // con el filtro la fila coincide con la posicion en partidosMostrados, no en partidos
	    return partidosMostrados.get(tablaPartidos.convertRowIndexToModel(fila));
	}
	
	// MODIFICAR UN PARTIDO EXISTENTE
	private void modificarPartido() {

	    // Obtenemos el partido seleccionado en la tabla
	    Partido seleccionado = getPartidoSeleccionado();

	    // Si no se ha seleccionado ningun partido, cancelamos
	    if (seleccionado == null) {
	        return;
	    }

	    // Abrimos el formulario con los datos del partido seleccionado
	    VentanaPartido formulario = new VentanaPartido(this, seleccionado);
	    formulario.setVisible(true);
	    refrescarRivales();
	    actualizarPartidos();

	    // Obtenemos el partido con los datos modificados
	    Partido modificado = formulario.getResultado();

	    // Si el usuario ha cancelado, no hacemos nada
	    if (modificado == null) {
	        return;
	    }

	    // Actualizamos el partido en la base de datos
	    if (GestorBD.actualizarPartido(modificado)) {

	        // Copiamos los nuevos datos al partido original
	        seleccionado.setRival(modificado.getRival());
	        seleccionado.setFecha(modificado.getFecha());
	        seleccionado.setLocalizacion(modificado.getLocalizacion());

	        // Actualizamos la tabla del calendario
	        actualizarPartidos();

	    } else {

	        // Mostramos un mensaje si ocurre algún error
	        mostrarErrorBD("modificar el partido");
	    }
	}
	
	// ELIMINAR UN PARTIDO EXISTENTE
	private void eliminarPartido() {

	    // Obtenemos el partido seleccionado en la tabla
	    Partido seleccionado = getPartidoSeleccionado();

	    // Si no se ha seleccionado ningun partido, cancelamos
	    if (seleccionado == null) {
	        return;
	    }

	    // Pedimos confirmación antes de eliminar el partido
	    int respuesta = JOptionPane.showConfirmDialog(this,
	            "¿Seguro que quieres eliminar el partido contra "
	            + seleccionado.getRival() + " del "
	            + seleccionado.getFecha() + "?",
	            "Confirmar", JOptionPane.YES_NO_OPTION);

	    // Si el usuario confirma la eliminacion:
	    if (respuesta == JOptionPane.YES_OPTION) {

	        // Eliminamos el partido de la base de datos
	        if (GestorBD.eliminarPartido(seleccionado.getId())) {

	            // Eliminamos el partido de la lista de Java
	            partidos.remove(seleccionado);

	            // Actualizamos la tabla del calendario
	            actualizarPartidos();

	        } else {

	            // Mostramos un mensaje si ocurre algún error
	            mostrarErrorBD("eliminar el partido");
	        }
	    }
	}
	
	
	
	// PESTAÑA ENTRENAMIENTOS
	private JPanel crearPanelEntrenamientos() {
	    JPanel panel = new JPanel(new BorderLayout(5, 5));
	    panel.setBorder(new EmptyBorder(10, 10, 10, 10));

	    String[] columnas = { "Fecha", "Tipo", "Asistencia", "Observaciones"};
	    modeloEntrenamientos = new DefaultTableModel(columnas, 0) {
	        private static final long serialVersionUID = 1L;

	        @Override
	        public boolean isCellEditable(int fila, int columna) {
	            return false;
	        }
	    };
	    tablaEntrenamientos = new JTable(modeloEntrenamientos);
	    tablaEntrenamientos.setRowHeight(28); // igual que enfermeria
	    // la asistencia ("3/5") se ve como barra de progreso
	    tablaEntrenamientos.getColumnModel().getColumn(2).setCellRenderer(new RendererProgreso());
	    panel.add(new JScrollPane(tablaEntrenamientos), BorderLayout.CENTER);

	    JPanel panelArriba = new JPanel(new FlowLayout(FlowLayout.RIGHT));
	    JButton btnAnadirEntrenamiento = new JButton("Añadir entrenamiento");
	    JButton btnModificarEntrenamiento = new JButton("Modificar");
	    JButton btnEliminarEntrenamiento = new JButton("Eliminar");
	    panelArriba.add(btnAnadirEntrenamiento);
	    panelArriba.add(btnModificarEntrenamiento);
	    panelArriba.add(btnEliminarEntrenamiento);
	    panel.add(panelArriba, BorderLayout.NORTH);

	    btnAnadirEntrenamiento.addActionListener(e -> anadirEntrenamiento());
	    btnModificarEntrenamiento.addActionListener(e -> modificarEntrenamiento());
	    btnEliminarEntrenamiento.addActionListener(e -> eliminarEntrenamiento());
	    return panel;
	}
	
	// PESTAÑA ESTADÍSTICAS
	private JPanel crearPanelEstadisticas() {
		    panelEstadisticas = new PanelEstadisticas(jugadores, partidos, entrenamientos);
		    return panelEstadisticas;
	}
 
	// PESTAÑA ENFERMERÍA

	private JPanel crearPanelEnfermeria() {
		JPanel panel = new JPanel(new BorderLayout(5, 5));
		panel.setBorder(new EmptyBorder(10, 10, 10, 10));
 
		panel.add(new JLabel("Jugadores lesionados:"), BorderLayout.NORTH);

		String[] columnas = { "Dorsal", "Jugador", "Lesión", "Inicio", "Recuperación estimada", "Días restantes" };
		modeloLesiones = new DefaultTableModel(columnas, 0) {
			private static final long serialVersionUID = 1L;
 
			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false; // la tabla es solo para ver
			}
		};
		tablaLesiones = new JTable(modeloLesiones);
		tablaLesiones.setRowHeight(28);
		panel.add(new JScrollPane(tablaLesiones), BorderLayout.CENTER);

		// Abajo: botones
		JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
		JButton btnRegistrar = new JButton("Registrar lesión");
		JButton btnModificarLesion = new JButton("Modificar lesión");
		JButton btnAlta = new JButton("Dar de alta");
		panelBotones.add(btnRegistrar);
		panelBotones.add(btnModificarLesion);
		panelBotones.add(btnAlta);
		panel.add(panelBotones, BorderLayout.SOUTH);

		btnRegistrar.addActionListener(e -> registrarLesion());
		btnModificarLesion.addActionListener(e -> modificarLesion());
		btnAlta.addActionListener(e -> darDeAlta());
 
		return panel;
	}
 

	// PESTAÑA OPCIONES
	private JPanel crearPanelOpciones() {
		JPanel panel = new JPanel(new BorderLayout(5, 5));
		panel.setBorder(new EmptyBorder(10, 10, 10, 10));

		JPanel panelEquipo = new JPanel(new BorderLayout(10, 10));
		panelEquipo.setBorder(BorderFactory.createTitledBorder("Datos del equipo"));

		// logo, igual que la foto en la ficha del jugador
		JPanel panelLogo = new JPanel(new BorderLayout(5, 5));
		panelLogo.setBorder(new EmptyBorder(10, 10, 10, 0));
		lblLogoOpciones = new JLabel("", JLabel.CENTER);
		lblLogoOpciones.setPreferredSize(new Dimension(120, 120));
		lblLogoOpciones.setBorder(BorderFactory.createLineBorder(Color.GRAY));
		JButton btnLogo = new JButton("Seleccionar logo");
		panelLogo.add(lblLogoOpciones, BorderLayout.CENTER);
		panelLogo.add(btnLogo, BorderLayout.SOUTH);
		panelEquipo.add(panelLogo, BorderLayout.WEST);

		JPanel panelForm = new JPanel(new GridLayout(4, 2, 5, 8));
		panelForm.setBorder(new EmptyBorder(10, 20, 10, 20));
		txtNombreEquipo = new JTextField();
		cmbCategoria = new JComboBox<>(Categoria.values());
		cmbNivel = new JComboBox<>(Nivel.values());
		txtTemporada = new JTextField();
		panelForm.add(new JLabel("Nombre:"));
		panelForm.add(txtNombreEquipo);
		panelForm.add(new JLabel("Categoría:"));
		panelForm.add(cmbCategoria);
		panelForm.add(new JLabel("Nivel:"));
		panelForm.add(cmbNivel);
		panelForm.add(new JLabel("Temporada:"));
		panelForm.add(txtTemporada);
		panelEquipo.add(panelForm, BorderLayout.CENTER);

		// arriba para que no se estire hasta abajo
		panel.add(panelEquipo, BorderLayout.NORTH);

		// Abajo: botones
		JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
		JButton btnGuardar = new JButton("Guardar cambios");
		JButton btnDeshacer = new JButton("Deshacer cambios");
		Estilo.botonSecundario(btnDeshacer); // botón secundario: blanco con borde azul
		panelBotones.add(btnGuardar);
		panelBotones.add(btnDeshacer);
		panel.add(panelBotones, BorderLayout.SOUTH);

		btnLogo.addActionListener(e -> seleccionarLogoEquipo());
		btnGuardar.addActionListener(e -> guardarOpciones());
		btnDeshacer.addActionListener(e -> rellenarOpciones());

		rellenarOpciones();
		return panel;
	}

	// pone en el formulario los datos guardados del equipo
	private void rellenarOpciones() {
		txtNombreEquipo.setText(equipo.getNombre());
		cmbCategoria.setSelectedItem(equipo.getCategoria());
		cmbNivel.setSelectedItem(equipo.getNivel());
		txtTemporada.setText(equipo.getTemporada());
		rutaLogoEquipo = equipo.getRutaLogo();
		lblLogoOpciones.setIcon(GestorFotos.cargarLogo(rutaLogoEquipo, 110));
	}

	private void seleccionarLogoEquipo() {
		JFileChooser selector = new JFileChooser();
		selector.setFileFilter(new FileNameExtensionFilter("Imágenes (JPG, PNG)", "jpg", "jpeg", "png"));

		if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			try {
				File archivoElegido = selector.getSelectedFile();
				rutaLogoEquipo = GestorFotos.guardarFoto(archivoElegido);
				lblLogoOpciones.setIcon(GestorFotos.cargarLogo(rutaLogoEquipo, 110));
			} catch (IOException ex) {
				JOptionPane.showMessageDialog(this, "No se pudo guardar la imagen.", "Error",
						JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	// primero se guarda en la bd y si va bien se cambia el equipo
	private void guardarOpciones() {
		String nombre = txtNombreEquipo.getText().trim();
		String temporada = txtTemporada.getText().trim();
		if (nombre.isEmpty()) {
			JOptionPane.showMessageDialog(this, "El nombre del equipo no puede estar vacío.", "Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}

		Equipo modificado = new Equipo(equipo.getId(), nombre, (Categoria) cmbCategoria.getSelectedItem(),
				(Nivel) cmbNivel.getSelectedItem(), temporada);
		modificado.setRutaLogo(rutaLogoEquipo);

		if (GestorBD.actualizarEquipo(modificado)) {
			equipo.setNombre(modificado.getNombre());
			equipo.setCategoria(modificado.getCategoria());
			equipo.setNivel(modificado.getNivel());
			equipo.setTemporada(modificado.getTemporada());
			equipo.setRutaLogo(modificado.getRutaLogo());
			mostrarEquipo();
			actualizarPartidos();
			JOptionPane.showMessageDialog(this, "Datos del equipo guardados.");
		} else {
			mostrarErrorBD("guardar los datos del equipo");
		}
	}

	// nombre y logo de nuestro equipo en la pestaña inicio
	private void mostrarEquipo() {
		lblLogoEquipo.setIcon(GestorFotos.cargarLogo(equipo.getRutaLogo(), TAM_LOGO_INICIO));
		lblLogoEquipo.setText(equipo.getNombre());
	}

	// ACCIONES DE LOS BOTONES
	// primero se cambia la bd y si va bien la lista
	private void anadirJugador() {
		VentanaFichaJugador ficha = new VentanaFichaJugador(this, null, false);
		ficha.setVisible(true); // el programa se queda aquí hasta que se cierra la ficha
 
		Jugador nuevo = ficha.getResultado();
		if (nuevo != null) {
			if (existeDorsal(nuevo.getDorsal(), null)) {
				JOptionPane.showMessageDialog(this, "Ya hay un jugador con el dorsal " + nuevo.getDorsal() + ".",
						"Error", JOptionPane.ERROR_MESSAGE);
				return;
			}
			if (GestorBD.insertarJugador(nuevo)) {
				jugadores.add(nuevo);
				actualizarTodo();
			} else {
				mostrarErrorBD("guardar el jugador");
			}
		}
	}
 
	private void modificarJugador() {
		Jugador seleccionado = getJugadorSeleccionado();
		if (seleccionado == null) {
			return;
		}
 
		VentanaFichaJugador ficha = new VentanaFichaJugador(this, seleccionado, false);
		ficha.setVisible(true);
 
		Jugador modificado = ficha.getResultado();
		if (modificado != null) {
			if (existeDorsal(modificado.getDorsal(), seleccionado)) {
				JOptionPane.showMessageDialog(this, "Ya hay otro jugador con el dorsal " + modificado.getDorsal() + ".",
						"Error", JOptionPane.ERROR_MESSAGE);
				return;
			}
			if (GestorBD.actualizarJugador(modificado)) {
				// copiamos los datos al jugador original
				seleccionado.setNombre(modificado.getNombre());
				seleccionado.setApellidos(modificado.getApellidos());
				seleccionado.setDorsal(modificado.getDorsal());
				seleccionado.setPosicion(modificado.getPosicion());
				seleccionado.setEdad(modificado.getEdad());
				seleccionado.setAltura(modificado.getAltura());
				seleccionado.setPeso(modificado.getPeso());
				seleccionado.setEstado(modificado.getEstado());
				seleccionado.setRutaFoto(modificado.getRutaFoto());
				actualizarTodo();
			} else {
				mostrarErrorBD("modificar el jugador");
			}
		}
	}
 
	private void eliminarJugador() {
		Jugador seleccionado = getJugadorSeleccionado();
		if (seleccionado == null) {
			return;
		}
 
		int respuesta = JOptionPane.showConfirmDialog(this,
				"¿Seguro que quieres eliminar a " + seleccionado.getNombreCompleto() + "?", "Confirmar",
				JOptionPane.YES_NO_OPTION);
 
		if (respuesta == JOptionPane.YES_OPTION) {
			if (GestorBD.eliminarJugador(seleccionado.getId())) {
				jugadores.remove(seleccionado);
				actualizarTodo();
			} else {
				mostrarErrorBD("eliminar el jugador");
			}
		}
	}
 
	private void verFicha() {
		Jugador seleccionado = getJugadorSeleccionado();
		if (seleccionado == null) {
			return;
		}
		VentanaFichaJugador ficha = new VentanaFichaJugador(this, seleccionado, true);
		ficha.setVisible(true);
	}
	
	private void anadirEntrenamiento() {
		// En los entrenamientos, primero se cambia la BD y, solo si ha ido bien,
		// se cambia la lista en memoria. Así las dos nunca quedan distintas.

			VentanaEntrenamiento formulario = new VentanaEntrenamiento(this, null);
			formulario.setVisible(true); // el programa se queda aquí hasta que se cierra el formulario

			Entrenamiento nuevo = formulario.getResultado();
			if (nuevo == null) {
				return; // se ha pulsado Cancelar
			}

			if (GestorBD.insertarEntrenamiento(nuevo)) { // además le pone el id que genera la BD
				entrenamientos.add(nuevo);
				actualizarTodo();
			} else {
				mostrarErrorBD("guardar el entrenamiento");
			}
		}

		private void modificarEntrenamiento() {
			Entrenamiento seleccionado = getEntrenamientoSeleccionado();
			if (seleccionado == null) {
				return;
			}

			VentanaEntrenamiento formulario = new VentanaEntrenamiento(this, seleccionado);
			formulario.setVisible(true);

			Entrenamiento modificado = formulario.getResultado(); // tiene el mismo id que el seleccionado
			if (modificado == null) {
				return;
			}

			if (GestorBD.actualizarEntrenamiento(modificado)) {
				// Copiamos los datos nuevos al objeto original (así conserva sus asistentes)
				seleccionado.setFecha(modificado.getFecha());
				seleccionado.setTipo(modificado.getTipo());
				seleccionado.setObservaciones(modificado.getObservaciones());
				actualizarTodo();
			} else {
				mostrarErrorBD("modificar el entrenamiento");
			}
		}

		private void eliminarEntrenamiento() {
			Entrenamiento seleccionado = getEntrenamientoSeleccionado();
			if (seleccionado == null) {
				return;
			}

			int respuesta = JOptionPane.showConfirmDialog(this,
					"¿Seguro que quieres eliminar el entrenamiento del " + seleccionado.getFecha() + "?", "Confirmar",
					JOptionPane.YES_NO_OPTION);

			if (respuesta == JOptionPane.YES_OPTION) {
				if (GestorBD.eliminarEntrenamiento(seleccionado.getId())) {
					entrenamientos.remove(seleccionado);
					actualizarTodo();
				} else {
					mostrarErrorBD("eliminar el entrenamiento");
				}
			}
		}
	
 
	// MÉTODOS AUXILIARES
		
		
		/** Devuelve el entrenamiento de la fila seleccionada, o null (con aviso) si no hay ninguna. */
		private Entrenamiento getEntrenamientoSeleccionado() {
			int fila = tablaEntrenamientos.getSelectedRow();
			if (fila == -1) {
				JOptionPane.showMessageDialog(this, "Selecciona primero un entrenamiento de la tabla.", "Aviso",
						JOptionPane.WARNING_MESSAGE);
				return null;
			}
			// La tabla se rellena en el mismo orden que la lista, así que la fila coincide con la posición
			return entrenamientos.get(fila);
		}

		/** Muestra un mensaje de error cuando falla una operación con la base de datos. */
		private void mostrarErrorBD(String accion) {
			JOptionPane.showMessageDialog(this, "No se ha podido " + accion + " en la base de datos.", "Error",
					JOptionPane.ERROR_MESSAGE);
		}	
	
	/** Devuelve el jugador de la fila seleccionada, o null (con aviso) si no hay ninguna. */
	private Jugador getJugadorSeleccionado() { 
		int fila = tabla.getSelectedRow();
		if (fila == -1) {
			JOptionPane.showMessageDialog(this, "Selecciona primero un jugador de la tabla.", "Aviso",
					JOptionPane.WARNING_MESSAGE);
			return null;
		}
		return jugadoresMostrados.get(fila);
	}
 
	/** Comprueba si ya existe un jugador con ese dorsal (ignorando al jugador "excepto"). */
	private boolean existeDorsal(int dorsal, Jugador excepto) {
		for (Jugador j : jugadores) {
			if (j != excepto && j.getDorsal() == dorsal) {
				return true;
			}
		}
		return false;
	}
 
	/** Actualiza todas las pestañas. */
	private void actualizarTodo() {
		actualizarTabla();
		actualizarResumen();
		actualizarPartidos();
		actualizarEntrenamientos();
		actualizarEnfermeria();
		
	}

	/** Rellena la tabla aplicando el buscador y el filtro de posición. */
	private void actualizarTabla() {
		modeloTabla.setRowCount(0); // vaciamos la tabla
		jugadoresMostrados.clear();
 
		String texto = txtBuscar.getText().trim().toLowerCase();
		String posicionElegida = (String) cmbPosicion.getSelectedItem();
 
		for (Jugador j : jugadores) {
			// Filtro por posición
			boolean cumplePosicion = posicionElegida.equals("Todas")
					|| j.getPosicion().toString().equals(posicionElegida);
 
			// Busqueda por nombre o dorsal
			boolean cumpleBusqueda = texto.isEmpty() || j.getNombreCompleto().toLowerCase().contains(texto)
					|| String.valueOf(j.getDorsal()).equals(texto);
 
			if (cumplePosicion && cumpleBusqueda) {
				jugadoresMostrados.add(j);
				modeloTabla.addRow(new Object[] { j.getDorsal(), GestorFotos.cargarIcono(j.getRutaFoto(), 70, 70), j.getNombreCompleto(), j.getPosicion(), j.getEdad(),
						j.getAltura(), j.getEstado() });
			}
		}
	}
 
	private void actualizarResumen() {
		int disponibles = 0;
		int lesionados = 0;
		for (Jugador j : jugadores) {
			if (j.getEstado() == EstadoJugador.DISPONIBLE) {
				disponibles++;
			} else {
				lesionados++;
			}
		}
		lblTotal.setText("Jugadores en plantilla: " + jugadores.size());
		lblDisponibles.setText("Disponibles: " + disponibles);
		lblLesionados.setText("Lesionados: " + lesionados);
	}
	
	private void actualizarPartidos() {
		modeloPartidos.setRowCount(0);
		partidosMostrados.clear();
	    Partido proximoPartido = null;

	    String texto = txtBuscarPartido.getText().trim().toLowerCase();
	    String resultadoElegido = (String) cmbResultado.getSelectedItem();

	    for (Partido p : partidos) {
	    	// Valores por defecto de un partido sin resultado
	    	String resultado = "-";
	    	String estado = "Pendiente";

	    	// Comprobamos si el partido tiene un resultado registrado
	    	if (p.tieneResultado()) {

	    	    // Obtenemos el marcador del partido
	    	    resultado = p.getPuntosEquipo() + " - " + p.getPuntosRival();

	    	    // Comprobamos si nuestro equipo ha ganado, perdido o empatado
	    	    if (p.getPuntosEquipo() > p.getPuntosRival()) {
	    	        estado = "Victoria";

	    	    } else if (p.getPuntosEquipo() < p.getPuntosRival()) {
	    	        estado = "Derrota";

	    	    } else {
	    	        estado = "Empate";
	    	    }
	    	}

	        // busqueda por rival o fecha y filtro por resultado, como en el roster
	        boolean cumpleBusqueda = texto.isEmpty() || p.getRival().getNombre().toLowerCase().contains(texto)
	                || p.getFecha().toString().contains(texto);
	        boolean cumpleResultado = resultadoElegido.equals("Todos") || resultadoElegido.equals(estado);

	        if (cumpleBusqueda && cumpleResultado) {
	            partidosMostrados.add(p);
	            modeloPartidos.addRow(new Object[] {
	                p.getFecha(), p.getRival(), p.getLocalizacion(), resultado, estado
	            });
	        }

	        // el proximo partido se busca entre todos, no solo los filtrados
	        if (!p.tieneResultado() && proximoPartido == null) {
	            proximoPartido = p;
	        }
	    }

	    if (proximoPartido != null) {
	    	lblPartidoEquipos.setText("VS");
	    	lblLogoRival.setIcon(GestorFotos.cargarLogo(proximoPartido.getRival().getRutaLogo(), TAM_LOGO_INICIO));
	    	lblLogoRival.setText(proximoPartido.getRival().getNombre());
	    	lblLogoRival.setVisible(true);
	    	lblPartidoFecha.setText("Fecha: " + proximoPartido.getFecha());
	    	lblPartidoLugar.setText("Lugar: " + proximoPartido.getLocalizacion());
	    } else {
	    	lblPartidoEquipos.setText("");
	    	lblLogoRival.setVisible(false);
	    	lblPartidoFecha.setText("No hay partidos pendientes");
	    	lblPartidoLugar.setText("");
	    }
	}
	
	// label con el logo arriba y el nombre debajo
	private JLabel crearLabelLogo() {
		JLabel lbl = new JLabel("", JLabel.CENTER);
		lbl.setVerticalTextPosition(JLabel.BOTTOM);
		lbl.setHorizontalTextPosition(JLabel.CENTER);
		return lbl;
	}

	// vuelve a leer los rivales de la bd por si se ha cambiado alguno (nombre o logo) en el formulario
	private void refrescarRivales() {
		List<Rival> rivales = GestorBD.cargarRivales();
		for (Partido p : partidos) {
			for (Rival r : rivales) {
				if (r.getId() == p.getRival().getId()) {
					p.setRival(r);
				}
			}
		}
	}

	private void actualizarEntrenamientos() {
		modeloEntrenamientos.setRowCount(0);
		
		for (Entrenamiento e: entrenamientos) {
			modeloEntrenamientos.addRow(new Object[] {
		            e.getFecha(), e.getTipo(), e.getAsistentes().size() +"/"+ jugadores.size(), e.getObservaciones()
		        });
		}
	}
	
	private void actualizarEnfermeria() {
		sincronizarLesiones();
 
		modeloLesiones.setRowCount(0);
		LocalDate hoy = LocalDate.now();
 
		for (Lesion l : lesiones) {
			String recuperacion = "Sin fecha";
			String dias = "-";
 
			if (l.getFechaEstimadaRecuperacion() != null) {
				recuperacion = l.getFechaEstimadaRecuperacion().toString();
				long d = ChronoUnit.DAYS.between(hoy, l.getFechaEstimadaRecuperacion());
				if (d < 0) {
					d = 0;
				}
				dias = String.valueOf(d);
			}
 
			modeloLesiones.addRow(new Object[] { l.getJugador().getDorsal(), l.getJugador().getNombreCompleto(),
					l.getTipoLesion(), l.getFechaInicio(), recuperacion, dias });
		}
	}
 
	/**
	 * Mantiene la lista de lesiones coherente con el estado de los jugadores
	 * (por ejemplo si se cambia el estado desde la ficha del Roster).
	 */
	private void sincronizarLesiones() {
		// 1) Quitamos las lesiones de jugadores que ya no están lesionados o ya no existen
		for (int i = lesiones.size() - 1; i >= 0; i--) {
			Lesion l = lesiones.get(i);
			Jugador j = l.getJugador();
			if (!jugadores.contains(j) || j.getEstado() != EstadoJugador.LESIONADO) {
				// tambien se borra de la bd
				GestorBD.eliminarLesion(l.getId());
				lesiones.remove(i);
			}
		}

		// 2) Los jugadores lesionados que no tengan lesión registrada reciben una por defecto
		for (Jugador j : jugadores) {
			if (j.getEstado() == EstadoJugador.LESIONADO && buscarLesion(j) == null) {
				Lesion nueva = new Lesion(0, j, "Sin especificar", LocalDate.now(), null, "");
				if (GestorBD.insertarLesion(nueva)) {
					lesiones.add(nueva);
				}
			}
		}
	}
 
	private Lesion buscarLesion(Jugador jugador) {
		for (Lesion l : lesiones) {
			if (l.getJugador() == jugador) {
				return l;
			}
		}
		return null;
	}
 
	/**
	 * Lo llama el hilo AltaAutomatica (dentro del hilo de Swing).
	 * Da de alta a los jugadores cuya fecha de recuperación ya ha llegado.
	 */
	private void comprobarAltas() {
		LocalDate hoy = LocalDate.now();
		String recuperados = "";
 
		for (int i = lesiones.size() - 1; i >= 0; i--) {
			Lesion l = lesiones.get(i);
			LocalDate fecha = l.getFechaEstimadaRecuperacion();
 
			// Las lesiones sin fecha no se dan de alta solas
			if (fecha != null && !fecha.isAfter(hoy)) {
				// si no se puede borrar de la bd se intenta en la siguiente vuelta del hilo
				if (!GestorBD.eliminarLesion(l.getId())) {
					continue;
				}
				l.getJugador().setEstado(EstadoJugador.DISPONIBLE);
				GestorBD.actualizarJugador(l.getJugador());
				recuperados = recuperados + "- " + l.getJugador().getNombreCompleto() + "\n";
				lesiones.remove(i);
			}
		}
 
		if (!recuperados.isEmpty()) {
			actualizarTodo();
			JOptionPane.showMessageDialog(this, "Altas automáticas (fecha de recuperación alcanzada):\n" + recuperados);
		}
	}
 
	private void registrarLesion() {
		// Solo se pueden lesionar los jugadores que están disponibles
		List<Jugador> disponibles = new ArrayList<>();
		for (Jugador j : jugadores) {
			if (j.getEstado() == EstadoJugador.DISPONIBLE) {
				disponibles.add(j);
			}
		}
		if (disponibles.isEmpty()) {
			JOptionPane.showMessageDialog(this, "No hay jugadores disponibles para registrar una lesión.");
			return;
		}
 
		VentanaLesion ventana = new VentanaLesion(this, disponibles);
		ventana.setVisible(true); // el programa se queda aquí hasta que se cierra la ventana
 
		Lesion nueva = ventana.getResultado();
		if (nueva != null) {
			if (GestorBD.insertarLesion(nueva)) {
				nueva.getJugador().setEstado(EstadoJugador.LESIONADO);
				GestorBD.actualizarJugador(nueva.getJugador());
				lesiones.add(nueva);
				actualizarTodo();
			} else {
				mostrarErrorBD("registrar la lesión");
			}
		}
	}
 
	// el jugador no se puede cambiar, solo el tipo, la fecha de recuperacion y las observaciones
	private void modificarLesion() {
		int fila = tablaLesiones.getSelectedRow();
		if (fila == -1) {
			JOptionPane.showMessageDialog(this, "Selecciona primero una lesión de la tabla.");
			return;
		}

		Lesion seleccionada = lesiones.get(fila);
		List<Jugador> lesionado = new ArrayList<>();
		lesionado.add(seleccionada.getJugador());

		VentanaLesion ventana = new VentanaLesion(this, lesionado, seleccionada);
		ventana.setVisible(true);

		Lesion modificada = ventana.getResultado(); // tiene el mismo id
		if (modificada == null) {
			return;
		}

		if (GestorBD.actualizarLesion(modificada)) {
			seleccionada.setTipoLesion(modificada.getTipoLesion());
			seleccionada.setFechaEstimadaRecuperacion(modificada.getFechaEstimadaRecuperacion());
			seleccionada.setObservaciones(modificada.getObservaciones());
			actualizarTodo();
		} else {
			mostrarErrorBD("modificar la lesión");
		}
	}

	private void darDeAlta() {
		int fila = tablaLesiones.getSelectedRow();
		if (fila == -1) {
			JOptionPane.showMessageDialog(this, "Selecciona primero una lesión de la tabla.");
			return;
		}
 
		Lesion lesion = lesiones.get(fila);
		int respuesta = JOptionPane.showConfirmDialog(this,
				"¿Dar de alta a " + lesion.getJugador().getNombreCompleto() + "?", "Confirmar alta",
				JOptionPane.YES_NO_OPTION);
		if (respuesta == JOptionPane.YES_OPTION) {
			if (GestorBD.eliminarLesion(lesion.getId())) {
				lesion.getJugador().setEstado(EstadoJugador.DISPONIBLE);
				GestorBD.actualizarJugador(lesion.getJugador());
				lesiones.remove(lesion);
				actualizarTodo();
			} else {
				mostrarErrorBD("dar de alta al jugador");
			}
		}
	}
}