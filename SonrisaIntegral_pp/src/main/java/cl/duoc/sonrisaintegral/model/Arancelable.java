package cl.duoc.sonrisaintegral.model;

/**
 * Comportamiento común de las atenciones que cobran adicionales clínicos.
 * <p>
 * Tanto {@link LimpiezaProfilaxis} como {@link EndodonciaRestauracion} implementan
 * esta interfaz. Así el controlador puede calcular el recargo y mostrar su detalle
 * sin conocer el tipo concreto de atención.
 */
public interface Arancelable {

    /**
     * @return monto del adicional clínico: aplicación de flúor o radiografía
     *         periapical, según el tipo de atención. Vale 0 si no corresponde.
     */
    double calcularRecargoClinico();

    /**
     * @return descripción legible del adicional clínico aplicado.
     */
    String getDetalleRecargo();
}
