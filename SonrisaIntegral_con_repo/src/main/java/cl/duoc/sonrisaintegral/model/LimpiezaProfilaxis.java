package cl.duoc.sonrisaintegral.model;

import java.time.LocalDate;

/**
 * Atención de Limpieza / Profilaxis.
 * <p>
 * Datos propios: cantidad de cuadrantes o sesiones (1 a 4) y si aplica flúor.
 * <p>
 * Costo estimado: $28.000 por cada cuadrante o sesión, más $6.000 si incluye
 * aplicación de flúor. El flúor se calcula como recargo clínico mediante la
 * interfaz {@link Arancelable}.
 */
public class LimpiezaProfilaxis extends Atencion {

    public static final String TIPO = "Limpieza / Profilaxis";
    public static final int CUADRANTES_MINIMO = 1;
    public static final int CUADRANTES_MAXIMO = 4;
    public static final double VALOR_CUADRANTE = 28000;
    public static final double VALOR_FLUOR = 6000;
    /** Regla R3: máximo de limpiezas no cerradas al mismo tiempo. */
    public static final int MAX_NO_CERRADAS = 12;

    private int cantidadCuadrantes;
    private boolean aplicaFluor;

    public LimpiezaProfilaxis(int id, Paciente paciente, LocalDate fechaAtencion,
                              String profesional, String estado,
                              int cantidadCuadrantes, boolean aplicaFluor) {
        super(id, paciente, fechaAtencion, profesional, estado);
        setCantidadCuadrantes(cantidadCuadrantes);
        this.aplicaFluor = aplicaFluor;
    }

    public int getCantidadCuadrantes() {
        return cantidadCuadrantes;
    }

    /** @param cantidadCuadrantes cantidad de cuadrantes o sesiones, entre 1 y 4. */
    public void setCantidadCuadrantes(int cantidadCuadrantes) {
        if (cantidadCuadrantes < CUADRANTES_MINIMO || cantidadCuadrantes > CUADRANTES_MAXIMO) {
            throw new IllegalArgumentException("La cantidad de cuadrantes debe estar entre 1 y 4.");
        }
        this.cantidadCuadrantes = cantidadCuadrantes;
    }

    public boolean isAplicaFluor() {
        return aplicaFluor;
    }

    /** @param aplicaFluor true si la atención incluye aplicación de flúor. */
    public void setAplicaFluor(boolean aplicaFluor) {
        this.aplicaFluor = aplicaFluor;
    }

    @Override
    public String getTipoAtencion() {
        return TIPO;
    }

    /** @return {@value #MAX_NO_CERRADAS}: máximo de limpiezas no cerradas (R3). */
    @Override
    public int getCapacidadMaximaNoCerradas() {
        return MAX_NO_CERRADAS;
    }

    @Override
    protected double calcularCostoBase() {
        return VALOR_CUADRANTE * cantidadCuadrantes;
    }

    @Override
    public double calcularRecargoClinico() {
        return aplicaFluor ? VALOR_FLUOR : 0;
    }

    @Override
    public String getDetalleRecargo() {
        return aplicaFluor ? "Aplicación de flúor" : "Sin recargo clínico";
    }
}
