package logica;

import java.util.List;

import clase.Partido;

public class EstadisticasRecursivas {

	// Suma los puntos anotados por el equipo en los partidos ya jugados
	public static int puntosAFavorR(List<Partido> partidos, int i) {
		if (i >= partidos.size()) {
			return 0; // CASO BASE (no quedan partidos)
		}
		Partido p = partidos.get(i);
		int puntos = 0;
		if (p.tieneResultado()) {
			puntos = p.getPuntosEquipo(); // sin jugar no suma
		}
		return puntos + puntosAFavorR(partidos, i + 1); // CASO RECURSIVO
	}

	// Igual, pero con los puntos que ha recibido el equipo
	public static int puntosEnContraR(List<Partido> partidos, int i) {
		if (i >= partidos.size()) {
			return 0;
		}
		Partido p = partidos.get(i);
		int puntos = 0;
		if (p.tieneResultado()) {
			puntos = p.getPuntosRival();
		}
		return puntos + puntosEnContraR(partidos, i + 1);
	}

	// Racha actual de victorias, contando hacia atrás (se llama con partidos.size() - 1)
	public static int rachaVictoriasR(List<Partido> partidos, int i) {
		if (i < 0) {
			return 0; // CASO BASE 1: no quedan partidos
		}
		Partido p = partidos.get(i);
		if (!p.tieneResultado()) {
			return rachaVictoriasR(partidos, i - 1); // sin jugar: se salta
		}
		if (p.getPuntosEquipo() <= p.getPuntosRival()) {
			return 0; // CASO BASE 2: derrota o empate corta la racha
		}
		return 1 + rachaVictoriasR(partidos, i - 1); // CASO RECURSIVO: victoria
	}
}