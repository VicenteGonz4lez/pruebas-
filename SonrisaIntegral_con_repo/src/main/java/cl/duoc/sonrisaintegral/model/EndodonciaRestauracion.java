package cl.duoc.sonrisaintegral.model;

import java.time.LocalDate;

/**
 * Atención de Endodoncia / Restauración.
 * <p>
 * Datos propios: cantidad de conductos o piezas tratadas (1 a 6) y si requiere
 * radiografía periapical.
 * <p>
 * Costo estimado: $55.000, más $18.000 por cada conducto o pieza tratada, más
 * $12.000 si requiere radiografía periapical. La radiografía se calcula como
 * recargo clínico mediante la interfaz {@link Arancelable}.
 */
public class EndodonciaRestauracion extends Atencion {

    public static final String TIPO = "Endodoncia / Restauración";
    public static final int CONDUCTOS_MINIMO = 1;
    public static final int CONDUCTOS_MAXIMO = 6;
    public static final double VALOR_BASE = 55000;
    public static final double VALOR_CONDUCTO = 18000;
    public static final double VALOR_RADIOGRAFIA = 12000;
    /** Regla R3: máximo de endodoncias no cerradas al mismo tiempo. */
    public static final int MAX_NO_CERRADAS = 8;

    private int cantidadConductos;
    private boolean requiereRadiografia;

    public EndodonciaRestauracion(int id, Paciente paciente, LocalDate fechaAtencion,
                                  String profesional, String estado,
                                  int cantidadConductos, boolean requiereRadiografia) {
        super(id, paciente, fechaAtencion, profesional, estado);
        setCantidadConductos(cantidadConductos);
        this.requiereRadiografia = requiereRadiografia;
    }

    public int getCantidadConductos() {
        return cantidadConductos;
    }

    /** @param cantidadConductos cantidad de conductos o piezas tratadas, entre 1 y 6. */
    public void setCantidadConductos(int cantidadConductos) {
        if (cantidadConductos < CONDUCTOS_MINIMO || cantidadConductos > CONDUCTOS_MAXIMO) {
            throw new IllegalArgumentException("La cantidad de conductos debe estar entre 1 y 6.");
        }
        this.cantidadConductos = cantidadConductos;
    }

    public boolean isRequiereRadiografia() {
        return requiereRadiografia;
    }

    /** @param requiereRadiografia true si la atención requiere radiografía periapical. */
    public void setRequiereRadiografia(boolean requiereRadiografia) {
        this.requiereRadiografia = requiereRadiografia;
    }

    @Override
    public String getTipoAtencion() {
        return TIPO;
    }

    /** @return {@value #MAX_NO_CERRADAS}: máximo de endodoncias no cerradas (R3). */
    @Override
    public int getCapacidadMaximaNoCerradas() {
        return MAX_NO_CERRADAS;
    }

    @Override
    protected double calcularCostoBase() {
        return VALOR_BASE + (VALOR_CONDUCTO * cantidadConductos);
    }

    @Override
    public double calcularRecargoClinico() {
        return requiereRadiografia ? VALOR_RADIOGRAFIA : 0;
    }

    @Override
    public String getDetalleRecargo() {
        return requiereRadiografia ? "Radiografía periapical" : "Sin recargo clínico";
    }
}
