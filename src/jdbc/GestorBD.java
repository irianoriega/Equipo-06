package jdbc;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import clase.Categoria;
import clase.Entrenamiento;
import clase.Equipo;
import clase.EstadoJugador;
import clase.Jugador;
import clase.Lesion;
import clase.LocalizacionPartido;
import clase.Nivel;
import clase.Partido;
import clase.Posicion;
import clase.Rival;
import clase.TipoEntrenamiento;
import java.sql.Types;


// Todo lo que tiene que ver con la base de datos está en esta clase.
// la bd es resources/db/hoopsmanager.db (fuera del jar para poder escribir en ella)
// y las tablas estan en hoopsmanager.sql, en este paquete
//
// Cada método sigue los mismos pasos que puso Unai el miercoles en clase
//   1. Abrir la conexión con la base de datos
//   2. Crear la sentencia SQL
//   3. Ejecutar la sentencia
//   4. Procesar los datos devueltos
//   5. Desconectar la BD

public class GestorBD {

	private static final String CARPETA_BD = "resources/db";
	private static final String URL_BD = "jdbc:sqlite:" + CARPETA_BD + "/hoopsmanager.db";
	// esta al lado de esta clase, asi se mete en el jar
	private static final String RUTA_SCRIPT = "hoopsmanager.sql";

	// CARGAR EL DRIVER (se llama una vez, al arrancar la aplicación desde Main)
	public static void cargarDriver() {
		// Cargar el driver de JDBC para SQLite (habiendo referenciado el jar de la carpeta lib)
		try {
			Class.forName("org.sqlite.JDBC");
			System.out.println("Driver cargado correctamente");
		} catch (ClassNotFoundException e) {
			System.err.println("No se ha podido cargar el driver de base de datos " + e.getMessage());
		}
	}

	// ABRIR LA CONEXIÓN (lo usan todos los métodos en el paso 1)
	private static Connection conectar() throws SQLException {
		// Si el archivo .db no existe, se crea una BD vacía nueva
		Connection conn = DriverManager.getConnection(URL_BD);

		// SQLite no comprueba las claves foráneas si no se activan en cada conexión
		PreparedStatement stmt = conn.prepareStatement("PRAGMA foreign_keys = ON");
		stmt.execute();
		stmt.close();

		return conn;
	}

	// CREAR LAS TABLAS
	// Ejecuta el script hoopsmanager.sql. Como usa CREATE TABLE IF NOT EXISTS,
	// solo crea las tablas que falten y no borra nada.
	public static boolean crearTablas() {
		// leer el script entero en un String
		String script;
		try (InputStream in = GestorBD.class.getResourceAsStream(RUTA_SCRIPT)) {
			if (in == null) {
				System.err.println("No se ha encontrado el script " + RUTA_SCRIPT + " en el paquete jdbc");
				return false;
			}
			script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			System.err.println("No se ha podido leer el script " + RUTA_SCRIPT + " " + e.getMessage());
			return false;
		}

		// sqlite crea el .db pero no la carpeta
		new File(CARPETA_BD).mkdirs();

		try {
			// 1. Abrir la conexión con la base de datos
			Connection conn = conectar();

			// El script tiene varias sentencias separadas por ";" y hay que lanzarlas de una en una
			for (String sentencia : script.split(";")) {
				if (!sentencia.isBlank()) {
					// 2. Crear la sentencia SQL
					PreparedStatement stmt = conn.prepareStatement(sentencia);
					// 3. Ejecutar la sentencia
					stmt.execute();
					stmt.close();
				}
			}
			// 4. Procesar los datos devueltos: un CREATE TABLE no devuelve datos

			pasarRivalesATabla(conn);

			// en las bd antiguas Equipo no tenia logo
			if (!tieneColumna(conn, "Equipo", "ruta_logo")) {
				PreparedStatement stmt = conn.prepareStatement("ALTER TABLE Equipo ADD COLUMN ruta_logo TEXT;");
				stmt.execute();
				stmt.close();
			}

			// 5. Desconectar la BD
			conn.close();
			return true;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al crear las tablas " + e.getMessage());
			return false;
		}
	}

	// en las bd antiguas el rival de Partido era un texto (columna rival).
	// se crea un Rival por cada nombre y se cambia la columna por rival_id
	private static void pasarRivalesATabla(Connection conn) throws SQLException {
		if (!tieneColumna(conn, "Partido", "rival")) {
			return;
		}

		String[] sentencias = {
				"ALTER TABLE Partido ADD COLUMN rival_id INTEGER REFERENCES Rival(id);",
				"INSERT OR IGNORE INTO Rival (nombre) SELECT DISTINCT rival FROM Partido;",
				"UPDATE Partido SET rival_id = (SELECT id FROM Rival WHERE Rival.nombre = Partido.rival);",
				"ALTER TABLE Partido DROP COLUMN rival;" };

		for (String sentencia : sentencias) {
			PreparedStatement stmt = conn.prepareStatement(sentencia);
			stmt.execute();
			stmt.close();
		}
	}

	// mira si la tabla tiene esa columna (sirve para las bd antiguas)
	private static boolean tieneColumna(Connection conn, String tabla, String columna) throws SQLException {
		boolean tiene = false;
		PreparedStatement stmt = conn.prepareStatement("PRAGMA table_info(" + tabla + ");");
		ResultSet rs = stmt.executeQuery();
		while (rs.next()) {
			if (rs.getString("name").equals(columna)) {
				tiene = true;
			}
		}
		rs.close();
		stmt.close();
		return tiene;
	}

	// CARGAR TODOS LOS ENTRENAMIENTOS (SELECT)
	// Devuelve la lista ordenada por fecha. Si hay un error, la devuelve vacía.
	public static List<Entrenamiento> cargarEntrenamientos() {
		List<Entrenamiento> entrenamientos = new ArrayList<>();

		try {
			// 1. Abrir la conexión con la base de datos
			Connection conn = conectar();

			// 2. Crear la sentencia SQL
			PreparedStatement stmt = conn.prepareStatement(
					"SELECT id, fecha, tipo, observaciones FROM Entrenamiento ORDER BY fecha;");

			// 3. Ejecutar la sentencia SELECT
			ResultSet rs = stmt.executeQuery();

			// 4. Procesar los datos devueltos: cada vuelta del while es una fila
			while (rs.next()) {
				int id = rs.getInt("id");
				LocalDate fecha = LocalDate.parse(rs.getString("fecha"));             // "2026-11-27" -> LocalDate
				TipoEntrenamiento tipo = TipoEntrenamiento.valueOf(rs.getString("tipo")); // "TECNICO" -> enum
				String observaciones = rs.getString("observaciones");

				entrenamientos.add(new Entrenamiento(id, fecha, tipo, observaciones));
			}

			// 5. Desconectar la BD
			rs.close();
			stmt.close();
			conn.close();

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al cargar los entrenamientos " + e.getMessage());
		}
		return entrenamientos;
	}

	// INSERTAR UN ENTRENAMIENTO (INSERT)
	// La BD le asigna el id (AUTOINCREMENT) y se lo guardamos al objeto con setId().
	public static boolean insertarEntrenamiento(Entrenamiento entrenamiento) {
		try {
			// 1. Abrir la conexión con la base de datos
			Connection conn = conectar();

			// 2. Crear la sentencia SQL: cada ? se rellena después con un set...()
			PreparedStatement stmt = conn.prepareStatement(
					"INSERT INTO Entrenamiento (fecha, tipo, observaciones) VALUES (?, ?, ?);",
					Statement.RETURN_GENERATED_KEYS); // para poder recuperar el id generado
			stmt.setString(1, entrenamiento.getFecha().toString()); // LocalDate -> "2026-11-27"
			stmt.setString(2, entrenamiento.getTipo().name());      // name() = "TECNICO" (toString() sería "Técnico")
			stmt.setString(3, entrenamiento.getObservaciones());

			// 3. Ejecutar la sentencia
			stmt.executeUpdate();

			// 4. Procesar los datos devueltos: el id que ha generado la BD
			ResultSet rs = stmt.getGeneratedKeys();
			if (rs.next()) {
				entrenamiento.setId(rs.getInt(1));
			}

			// 5. Desconectar la BD
			rs.close();
			stmt.close();
			conn.close();
			return true;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al insertar el entrenamiento " + e.getMessage());
			return false;
		}
	}

	// MODIFICAR UN ENTRENAMIENTO (UPDATE)
	// Actualiza la fila que tiene el mismo id que el entrenamiento.
	public static boolean actualizarEntrenamiento(Entrenamiento entrenamiento) {
		try {
			// 1. Abrir la conexión con la base de datos
			Connection conn = conectar();

			// 2. Crear la sentencia SQL
			PreparedStatement stmt = conn.prepareStatement(
					"UPDATE Entrenamiento SET fecha = ?, tipo = ?, observaciones = ? WHERE id = ?;");
			stmt.setString(1, entrenamiento.getFecha().toString());
			stmt.setString(2, entrenamiento.getTipo().name());
			stmt.setString(3, entrenamiento.getObservaciones());
			stmt.setInt(4, entrenamiento.getId());

			// 3. Ejecutar la sentencia: devuelve cuántas filas ha cambiado
			int filas = stmt.executeUpdate();

			// 4. Procesar los datos devueltos: si no ha cambiado ninguna fila, ese id no existía
			boolean actualizado = filas > 0;

			// 5. Desconectar la BD
			stmt.close();
			conn.close();
			return actualizado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al actualizar el entrenamiento " + e.getMessage());
			return false;
		}
	}

	// ELIMINAR UN ENTRENAMIENTO (DELETE)
	// Primero se borran sus asistencias, porque apuntan al entrenamiento (clave foránea).
	public static boolean eliminarEntrenamiento(int id) {
		try {
			// 1. Abrir la conexión con la base de datos
			Connection conn = conectar();

			// 2. Crear las sentencias SQL
			PreparedStatement stmtAsistencia = conn.prepareStatement(
					"DELETE FROM Asistencia WHERE entrenamiento_id = ?;");
			stmtAsistencia.setInt(1, id);

			PreparedStatement stmtEntrenamiento = conn.prepareStatement(
					"DELETE FROM Entrenamiento WHERE id = ?;");
			stmtEntrenamiento.setInt(1, id);

			// 3. Ejecutar las sentencias (en este orden)
			stmtAsistencia.executeUpdate();
			int filas = stmtEntrenamiento.executeUpdate();

			// 4. Procesar los datos devueltos: si no se ha borrado ninguna fila, ese id no existía
			boolean eliminado = filas > 0;

			// 5. Desconectar la BD
			stmtAsistencia.close();
			stmtEntrenamiento.close();
			conn.close();
			return eliminado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al eliminar el entrenamiento " + e.getMessage());
			return false;
		}
	}
	
	////PARTIDOS
	// CARGAR TODOS LOS PARTIDOS
	public static List<Partido> cargarPartidos() {
		// Lista vacia donde guardamos los partidos
	    List<Partido> partidos = new ArrayList<>();
	    
	    // Consulta SQL para obtener todos los partidos de la BD
	    // con el join se saca tambien el nombre y el logo del rival
	    String sql = "SELECT p.id, p.fecha, p.localizacion, p.puntos_equipo, p.puntos_rival, "
	            + "r.id AS rival_id, r.nombre, r.ruta_logo "
	            + "FROM Partido p JOIN Rival r ON p.rival_id = r.id "
	            + "ORDER BY p.fecha, p.id";
	    
	    // Establecemos la conexión con la base de datos
	    try (Connection conn = conectar();
	         PreparedStatement stmt = conn.prepareStatement(sql);
	         ResultSet rs = stmt.executeQuery()) {
	    	
	    	// Recorremos cada uno de los partidos obtenidos
	        while (rs.next()) {
	            Rival rival = new Rival(rs.getInt("rival_id"), rs.getString("nombre"), rs.getString("ruta_logo"));
	            Partido p = new Partido(
	                    rs.getInt("id"),
	                    rival,
	                    LocalDate.parse(rs.getString("fecha")),
	                    LocalizacionPartido.valueOf(rs.getString("localizacion"))
	            );
	            
	            // Obtenemos los puntos de nuestro equipo
	            int puntosEquipo = rs.getInt("puntos_equipo");
	            // Comprobamos si los puntos son NULL en la BD
	            boolean sinPuntosEquipo = rs.wasNull();
	            
	            // Obtenemos los puntos del equipo rival
	            int puntosRival = rs.getInt("puntos_rival");
	            // Comprobamos si los puntos son NULL en la BD
	            boolean sinPuntosRival = rs.wasNull();

	            // Si ambos tienen puntos registrar resultado
	            if (!sinPuntosEquipo && !sinPuntosRival) {
	                p.registrarResultado(puntosEquipo, puntosRival);
	            }
	            
	            // Añadimos el partido a nuestra lista de partidos
	            partidos.add(p);
	        }
	        
	    } catch (SQLException e) {
	        System.err.println("Error al cargar partidos: "
	                + e.getMessage());
	    }

	    return partidos;
	}
	
	// INSERTAR UN PARTIDO (INSERT)
	public static boolean insertarPartido(Partido p) {
		// Consulta SQL para insertar un nuevo partido en la BD
		// Las interrogaciones se sustituiran por los datos del partido
	    String sql = "INSERT INTO Partido "
	            + "(rival_id, fecha, localizacion, puntos_equipo, puntos_rival) "
	            + "VALUES (?, ?, ?, ?, ?)";
	    
	    // Establecemos la conexion y preparamos la consulta SQL
	    // RETURN_GENERATED_KEYS permite recuperar el ID generado por la BD
	    try (Connection conn = conectar();
	    		PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
	    	// Introducimos los datos del partido en la consulta SQL
	    	stmt.setInt(1, p.getRival().getId());
	        stmt.setString(2, p.getFecha().toString());
	        stmt.setString(3, p.getLocalizacion().name());
	        
	        // Comprobamos si el partido tiene un resultado registrado
	        // Si tiene resultado, guardamos los puntos de ambos equipos
	        if (p.tieneResultado()) {
	            stmt.setInt(4, p.getPuntosEquipo());
	            stmt.setInt(5, p.getPuntosRival());
	        } 
	        // Si no tiene resultado, guardamos los puntos como NULL
            // Esto indica que el partido esta pendiente
	        else {
	            stmt.setNull(4, Types.INTEGER);
	            stmt.setNull(5, Types.INTEGER);
	        }
	        // Ejecutamos la consulta para comprobar si se inserta el partido
	        if (stmt.executeUpdate() == 0) {
	            return false;
	        }
	        
	        // Recuperamos el ID generado automaticamente por la BD
	        try (ResultSet rs = stmt.getGeneratedKeys()) {
	        	// Comprobamos si se ha generado un ID y se lo asignamos al partido
	            if (rs.next()) {
	                p.setId(rs.getInt(1));
	                return true;
	            }
	        }

	    } catch (SQLException e) {
	        System.err.println("Error al insertar partido: "
	                + e.getMessage());
	    }

	    return false;
	}
	
	// MODIFICAR UN PARTIDO
	public static boolean actualizarPartido(Partido p) {
		// Consulta SQL para modificar el rival, la fecha y la localizacion
	    // del partido que tenga el identificador
	    String sql = "UPDATE Partido SET rival_id = ?, "
	            + "fecha = ?, localizacion = ? WHERE id = ?";
	    
	    // Establecemos la conexion con la BD y preparamos la consulta SQL
	    try (Connection conn = conectar();
	         PreparedStatement stmt = conn.prepareStatement(sql)) {
	    	// Introducimos los datos
	        stmt.setInt(1, p.getRival().getId());
	        stmt.setString(2, p.getFecha().toString());
	        stmt.setString(3, p.getLocalizacion().name());
	        stmt.setInt(4, p.getId());

	        return stmt.executeUpdate() > 0;

	    } catch (SQLException e) {
	        System.err.println("Error al modificar partido: "
	                + e.getMessage());

	        return false;
	    }
	}
	
	// GUARDAR EL RESULTADO DE UN PARTIDO
	public static boolean registrarResultado(int id,
	        int puntosEquipo, int puntosRival) {
		
		// Comprobamos que las puntuaciones no sean negativas
	    // Si alguna es negativa, cancelamos la operacion
	    if (puntosEquipo < 0 || puntosRival < 0) {
	        return false;
	    }
	    
	    // Consulta SQL para actualizar los puntos de ambos equipos
	    // del partido que tenga el identificador
	    String sql = "UPDATE Partido SET puntos_equipo = ?, "
	            + "puntos_rival = ? WHERE id = ?";
	    
	    // Establecemos la conexion con la BD y preparamos la consulta SQL
	    try (Connection conn = conectar();
	         PreparedStatement stmt = conn.prepareStatement(sql)) {
	    	// Introducimos los datos
	        stmt.setInt(1, puntosEquipo);
	        stmt.setInt(2, puntosRival);
	        stmt.setInt(3, id);

	        return stmt.executeUpdate() > 0;

	    } catch (SQLException e) {
	        System.err.println("Error al guardar resultado: "
	                + e.getMessage());

	        return false;
	    }
	}
	
	// ELIMINAR UN PARTIDO (DELETE)
	public static boolean eliminarPartido(int id) {
		// Consulta SQL para eliminar partido por identificador
	    String sql = "DELETE FROM Partido WHERE id = ?";
	    // Establecemos la conexión con la BD y preparamos la consulta SQL
	    try (Connection conn = conectar();
	         PreparedStatement stmt = conn.prepareStatement(sql)) {
	    	// Indicamos el ID del partido que queremos eliminar
	        stmt.setInt(1, id);

	        return stmt.executeUpdate() > 0;

	    } catch (SQLException e) {
	        System.err.println("Error al eliminar partido: "
	                + e.getMessage());

	        return false;
	    }
	}

	//// NUESTRO EQUIPO

	// rellena el equipo con los datos de la bd. devuelve false si todavia no hay ninguno guardado
	public static boolean cargarEquipo(Equipo equipo) {
		boolean encontrado = false;

		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"SELECT id, nombre, categoria, nivel, temporada, ruta_logo FROM Equipo ORDER BY id LIMIT 1;");

			ResultSet rs = stmt.executeQuery();

			if (rs.next()) {
				equipo.setId(rs.getInt("id"));
				equipo.setNombre(rs.getString("nombre"));
				// categoria y nivel pueden ser null
				if (rs.getString("categoria") != null) {
					equipo.setCategoria(Categoria.valueOf(rs.getString("categoria")));
				}
				if (rs.getString("nivel") != null) {
					equipo.setNivel(Nivel.valueOf(rs.getString("nivel")));
				}
				equipo.setTemporada(rs.getString("temporada"));
				equipo.setRutaLogo(rs.getString("ruta_logo"));
				encontrado = true;
			}

			rs.close();
			stmt.close();
			conn.close();

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al cargar el equipo " + e.getMessage());
		}
		return encontrado;
	}

	// inserta el equipo y le pone el id que genera la bd
	public static boolean insertarEquipo(Equipo equipo) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"INSERT INTO Equipo (nombre, categoria, nivel, temporada, ruta_logo) VALUES (?, ?, ?, ?, ?);",
					Statement.RETURN_GENERATED_KEYS);
			stmt.setString(1, equipo.getNombre());
			stmt.setString(2, equipo.getCategoria().name());
			stmt.setString(3, equipo.getNivel().name());
			stmt.setString(4, equipo.getTemporada());
			stmt.setString(5, equipo.getRutaLogo());

			stmt.executeUpdate();

			ResultSet rs = stmt.getGeneratedKeys();
			if (rs.next()) {
				equipo.setId(rs.getInt(1));
			}

			rs.close();
			stmt.close();
			conn.close();
			return true;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al insertar el equipo " + e.getMessage());
			return false;
		}
	}

	// modifica los datos del equipo con ese id
	public static boolean actualizarEquipo(Equipo equipo) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"UPDATE Equipo SET nombre = ?, categoria = ?, nivel = ?, temporada = ?, ruta_logo = ? WHERE id = ?;");
			stmt.setString(1, equipo.getNombre());
			stmt.setString(2, equipo.getCategoria().name());
			stmt.setString(3, equipo.getNivel().name());
			stmt.setString(4, equipo.getTemporada());
			stmt.setString(5, equipo.getRutaLogo());
			stmt.setInt(6, equipo.getId());

			int filas = stmt.executeUpdate();
			boolean actualizado = filas > 0;

			stmt.close();
			conn.close();
			return actualizado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al actualizar el equipo " + e.getMessage());
			return false;
		}
	}

	//// RIVALES

	// carga los rivales ordenados por nombre
	public static List<Rival> cargarRivales() {
		List<Rival> rivales = new ArrayList<>();

		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"SELECT id, nombre, ruta_logo FROM Rival ORDER BY nombre;");

			ResultSet rs = stmt.executeQuery();

			while (rs.next()) {
				rivales.add(new Rival(rs.getInt("id"), rs.getString("nombre"), rs.getString("ruta_logo")));
			}

			rs.close();
			stmt.close();
			conn.close();

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al cargar los rivales " + e.getMessage());
		}
		return rivales;
	}

	// inserta el rival y le pone el id que genera la bd
	public static boolean insertarRival(Rival rival) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"INSERT INTO Rival (nombre, ruta_logo) VALUES (?, ?);",
					Statement.RETURN_GENERATED_KEYS);
			stmt.setString(1, rival.getNombre());
			stmt.setString(2, rival.getRutaLogo());

			stmt.executeUpdate();

			ResultSet rs = stmt.getGeneratedKeys();
			if (rs.next()) {
				rival.setId(rs.getInt(1));
			}

			rs.close();
			stmt.close();
			conn.close();
			return true;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al insertar el rival " + e.getMessage());
			return false;
		}
	}

	// modifica el nombre y el logo del rival con ese id
	public static boolean actualizarRival(Rival rival) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"UPDATE Rival SET nombre = ?, ruta_logo = ? WHERE id = ?;");
			stmt.setString(1, rival.getNombre());
			stmt.setString(2, rival.getRutaLogo());
			stmt.setInt(3, rival.getId());

			int filas = stmt.executeUpdate();
			boolean actualizado = filas > 0;

			stmt.close();
			conn.close();
			return actualizado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al actualizar el rival " + e.getMessage());
			return false;
		}
	}

	//// ROSTER

	// carga los jugadores ordenados por dorsal
	public static List<Jugador> cargarJugadores() {
		List<Jugador> jugadores = new ArrayList<>();

		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"SELECT id, nombre, apellidos, dorsal, posicion, edad, altura, peso, estado, ruta_foto "
							+ "FROM Jugador ORDER BY dorsal;");

			ResultSet rs = stmt.executeQuery();

			while (rs.next()) {
				int id = rs.getInt("id");
				String nombre = rs.getString("nombre");
				String apellidos = rs.getString("apellidos");
				int dorsal = rs.getInt("dorsal");
				Posicion posicion = Posicion.valueOf(rs.getString("posicion"));
				int edad = rs.getInt("edad");
				double altura = rs.getDouble("altura");
				double peso = rs.getDouble("peso");
				EstadoJugador estado = EstadoJugador.valueOf(rs.getString("estado"));

				Jugador jugador = new Jugador(id, nombre, apellidos, dorsal, posicion, edad, altura, peso, estado);
				jugador.setRutaFoto(rs.getString("ruta_foto")); // null si no tiene foto

				jugadores.add(jugador);
			}

			rs.close();
			stmt.close();
			conn.close();

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al cargar los jugadores " + e.getMessage());
		}
		return jugadores;
	}

	// inserta el jugador y le pone el id que genera la bd
	public static boolean insertarJugador(Jugador jugador) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"INSERT INTO Jugador (nombre, apellidos, dorsal, posicion, edad, altura, peso, estado, ruta_foto) "
							+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?);",
					Statement.RETURN_GENERATED_KEYS);
			stmt.setString(1, jugador.getNombre());
			stmt.setString(2, jugador.getApellidos());
			stmt.setInt(3, jugador.getDorsal());
			stmt.setString(4, jugador.getPosicion().name()); // name() y no toString()
			stmt.setInt(5, jugador.getEdad());
			stmt.setDouble(6, jugador.getAltura());
			stmt.setDouble(7, jugador.getPeso());
			stmt.setString(8, jugador.getEstado().name());
			stmt.setString(9, jugador.getRutaFoto());

			stmt.executeUpdate();

			// id generado
			ResultSet rs = stmt.getGeneratedKeys();
			if (rs.next()) {
				jugador.setId(rs.getInt(1));
			}

			rs.close();
			stmt.close();
			conn.close();
			return true;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al insertar el jugador " + e.getMessage());
			return false;
		}
	}

	// modifica el jugador con ese id
	public static boolean actualizarJugador(Jugador jugador) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"UPDATE Jugador SET nombre = ?, apellidos = ?, dorsal = ?, posicion = ?, edad = ?, "
							+ "altura = ?, peso = ?, estado = ?, ruta_foto = ? WHERE id = ?;");
			stmt.setString(1, jugador.getNombre());
			stmt.setString(2, jugador.getApellidos());
			stmt.setInt(3, jugador.getDorsal());
			stmt.setString(4, jugador.getPosicion().name());
			stmt.setInt(5, jugador.getEdad());
			stmt.setDouble(6, jugador.getAltura());
			stmt.setDouble(7, jugador.getPeso());
			stmt.setString(8, jugador.getEstado().name());
			stmt.setString(9, jugador.getRutaFoto());
			stmt.setInt(10, jugador.getId());

			// si no cambia ninguna fila es que ese id no existe
			int filas = stmt.executeUpdate();
			boolean actualizado = filas > 0;

			stmt.close();
			conn.close();
			return actualizado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al actualizar el jugador " + e.getMessage());
			return false;
		}
	}

	// borra el jugador. antes hay que borrar sus asistencias, estadisticas y lesiones por las claves foraneas
	public static boolean eliminarJugador(int id) {
		try {
			Connection conn = conectar();

			PreparedStatement stmtAsistencia = conn.prepareStatement(
					"DELETE FROM Asistencia WHERE jugador_id = ?;");
			stmtAsistencia.setInt(1, id);

			PreparedStatement stmtEstadistica = conn.prepareStatement(
					"DELETE FROM Estadistica WHERE jugador_id = ?;");
			stmtEstadistica.setInt(1, id);

			PreparedStatement stmtLesion = conn.prepareStatement(
					"DELETE FROM Lesion WHERE jugador_id = ?;");
			stmtLesion.setInt(1, id);

			PreparedStatement stmtJugador = conn.prepareStatement(
					"DELETE FROM Jugador WHERE id = ?;");
			stmtJugador.setInt(1, id);

			stmtAsistencia.executeUpdate();
			stmtEstadistica.executeUpdate();
			stmtLesion.executeUpdate();
			int filas = stmtJugador.executeUpdate();
			boolean eliminado = filas > 0;

			stmtAsistencia.close();
			stmtEstadistica.close();
			stmtLesion.close();
			stmtJugador.close();
			conn.close();
			return eliminado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al eliminar el jugador " + e.getMessage());
			return false;
		}
	}

	//// ENFERMERIA

	// carga las lesiones. en la bd solo esta el jugador_id, por eso se le pasa la lista
	// de jugadores, para enlazar cada lesion con su jugador
	public static List<Lesion> cargarLesiones(List<Jugador> jugadores) {
		List<Lesion> lesiones = new ArrayList<>();

		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"SELECT id, jugador_id, tipo_lesion, fecha_inicio, fecha_estimada_recuperacion, observaciones "
							+ "FROM Lesion ORDER BY fecha_inicio, id;");

			ResultSet rs = stmt.executeQuery();

			while (rs.next()) {
				int id = rs.getInt("id");
				int jugadorId = rs.getInt("jugador_id");
				String tipoLesion = rs.getString("tipo_lesion");
				LocalDate fechaInicio = LocalDate.parse(rs.getString("fecha_inicio"));
				String observaciones = rs.getString("observaciones");

				// la fecha de recuperacion puede ser null
				LocalDate fechaRecuperacion = null;
				String textoRecuperacion = rs.getString("fecha_estimada_recuperacion");
				if (textoRecuperacion != null) {
					fechaRecuperacion = LocalDate.parse(textoRecuperacion);
				}

				Jugador jugador = null;
				for (Jugador j : jugadores) {
					if (j.getId() == jugadorId) {
						jugador = j;
					}
				}

				if (jugador != null) {
					lesiones.add(new Lesion(id, jugador, tipoLesion, fechaInicio, fechaRecuperacion, observaciones));
				}
			}

			rs.close();
			stmt.close();
			conn.close();

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al cargar las lesiones " + e.getMessage());
		}
		return lesiones;
	}

	// inserta la lesion y le pone el id que genera la bd
	public static boolean insertarLesion(Lesion lesion) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"INSERT INTO Lesion (jugador_id, tipo_lesion, fecha_inicio, fecha_estimada_recuperacion, observaciones) "
							+ "VALUES (?, ?, ?, ?, ?);",
					Statement.RETURN_GENERATED_KEYS);
			stmt.setInt(1, lesion.getJugador().getId());
			stmt.setString(2, lesion.getTipoLesion());
			stmt.setString(3, lesion.getFechaInicio().toString());
			// sin fecha de recuperacion se guarda null
			if (lesion.getFechaEstimadaRecuperacion() != null) {
				stmt.setString(4, lesion.getFechaEstimadaRecuperacion().toString());
			} else {
				stmt.setNull(4, Types.VARCHAR);
			}
			stmt.setString(5, lesion.getObservaciones());

			stmt.executeUpdate();

			ResultSet rs = stmt.getGeneratedKeys();
			if (rs.next()) {
				lesion.setId(rs.getInt(1));
			}

			rs.close();
			stmt.close();
			conn.close();
			return true;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al insertar la lesión " + e.getMessage());
			return false;
		}
	}

	// modifica la lesion con ese id (el jugador no cambia)
	public static boolean actualizarLesion(Lesion lesion) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"UPDATE Lesion SET tipo_lesion = ?, fecha_inicio = ?, fecha_estimada_recuperacion = ?, "
							+ "observaciones = ? WHERE id = ?;");
			stmt.setString(1, lesion.getTipoLesion());
			stmt.setString(2, lesion.getFechaInicio().toString());
			if (lesion.getFechaEstimadaRecuperacion() != null) {
				stmt.setString(3, lesion.getFechaEstimadaRecuperacion().toString());
			} else {
				stmt.setNull(3, Types.VARCHAR);
			}
			stmt.setString(4, lesion.getObservaciones());
			stmt.setInt(5, lesion.getId());

			int filas = stmt.executeUpdate();
			boolean actualizado = filas > 0;

			stmt.close();
			conn.close();
			return actualizado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al actualizar la lesión " + e.getMessage());
			return false;
		}
	}

	// borra la lesion (se usa al dar de alta)
	public static boolean eliminarLesion(int id) {
		try {
			Connection conn = conectar();

			PreparedStatement stmt = conn.prepareStatement(
					"DELETE FROM Lesion WHERE id = ?;");
			stmt.setInt(1, id);

			int filas = stmt.executeUpdate();
			boolean eliminado = filas > 0;

			stmt.close();
			conn.close();
			return eliminado;

		} catch (SQLException e) {
			System.err.println("Ha habido un error de JDBC/SQL al eliminar la lesión " + e.getMessage());
			return false;
		}
	}
}
