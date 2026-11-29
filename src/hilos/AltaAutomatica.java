package hilos;

import javax.swing.SwingUtilities;

// cada cierto tiempo, ejecuta una tarea en segundo plano
//(en nuestro caso, comprobar si hay jugadores lesionados que ya se han recuperado).
 
// para poner esto en juego meter un jugador con la fecha actual como alta y ver como el hilo no lo va a dejar registrar

public class AltaAutomatica implements Runnable {

	private final Runnable tarea;      // lo que hay que hacer en cada vuelta
	private final int segundosEspera;  // cada cuántos segundos se repite

	public AltaAutomatica(Runnable tarea, int segundosEspera) {
		this.tarea = tarea;
		this.segundosEspera = segundosEspera;
	}

	@Override
	public void run() {
		while (!Thread.currentThread().isInterrupted()) {
			try {
				Thread.sleep(segundosEspera * 1000L); // el hilo espera sin bloquear la ventana
			} catch (InterruptedException e) {
				return; // la ventana se ha cerrado: el hilo termina
			}

			// Se manda la tarea al hilo de Swing
			SwingUtilities.invokeLater(tarea);
		}
	}
}
