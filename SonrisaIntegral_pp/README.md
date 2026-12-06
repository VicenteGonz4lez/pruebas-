# Sonrisa Integral — Atenciones odontológicas

**DSY1102 Desarrollo Orientado a Objetos · Proyecto basado en la arquitectura de CineEstrella**

Aplicación de escritorio JavaFX que registra, lista, edita y elimina las atenciones de la
**Clínica Odontológica Sonrisa Integral**. Las atenciones se guardan en **MySQL** y se modelan
con herencia: una clase abstracta `Atencion` y dos subclases, `LimpiezaProfilaxis` y
`EndodonciaRestauracion`.

---

## 1. Qué hace la aplicación

| Zona | Qué contiene |
|---|---|
| Formulario (izquierda) | Paciente, tipo de atención, código, fecha (dd-mm-aaaa), profesional y estado. Debajo aparecen solo los campos del tipo elegido: **cuadrantes y flúor** para Limpieza, **conductos y radiografía** para Endodoncia |
| Tabla (derecha) | Código, paciente, tipo, fecha, profesional, estado y **costo estimado** |
| Botones | Registrar o Guardar cambios, Cancelar edición, Editar, Eliminar y **Nuevo paciente…** (junto al ComboBox de paciente) |
| Ventana «Registrar paciente» (modal) | RUT, nombres, apellido paterno, apellido materno (opcional) y teléfono para **registrar un paciente nuevo** |
| Área de mensajes (abajo) | Avisos de éxito, información o error |

El paciente nuevo se agrega con el botón **Nuevo paciente…**, que abre una ventana secundaria
modal (`paciente-view.fxml`). Esa ventana solo valida los datos y los devuelve a la ventana
principal, que los guarda en la base de datos. Al registrarlo, queda seleccionado en el
ComboBox de pacientes. Si los datos son inválidos, el error aparece en la misma ventana
secundaria y esta no se cierra.

Al elegir el tipo de atención, el formulario **habilita solo los campos de ese tipo**.

El **código** es **autoincremental**: al registrar, el campo permanece deshabilitado y la base de
datos asigna el siguiente número (`id_atencion AUTO_INCREMENT`), que se muestra como `ODO-` + cuatro
dígitos. El campo solo se habilita al pulsar **Editar**, que es el único momento en que el código
puede modificarse (se valida el formato y que no pertenezca a otra atención). Al editar, el
**tipo** queda bloqueado porque un objeto no cambia de clase.

### Reglas de cálculo

| Tipo | Fórmula | Ejemplo |
|---|---|---|
| Limpieza / Profilaxis | $28.000 × cuadrantes + $6.000 si aplica flúor | 3 cuadrantes + flúor = **$90.000** |
| Endodoncia / Restauración | $55.000 + $18.000 × conductos + $12.000 si requiere radiografía | 2 conductos + radiografía = **$103.000** |

El flúor y la radiografía se calculan como **recargo clínico** mediante la interfaz `Arancelable`,
que implementan ambos tipos de atención.

---

## 2. Requisitos de la ficha

| Código | Requisito | Dónde está |
|---|---|---|
| C1 | Atención con fecha válida, profesional obligatorio y datos propios de cada tipo | `Atencion`, `LimpiezaProfilaxis`, `EndodonciaRestauracion` |
| C2 | Costo estimado con la regla de cada tipo | `calcularCostoEstimado()`, `calcularCostoBase()`, `calcularRecargoClinico()` |
| C3 | Interfaz `Arancelable` con `calcularRecargoClinico()` | `model/Arancelable.java` |
| C4 | Paciente con RUT, nombres, apellido paterno, apellido materno (opcional) y teléfono de 9 dígitos; relación 1:N | `Paciente`, tabla `paciente`, FK `rut_paciente` |
| C5 | Código único `ODO-` + cuatro dígitos, generado por `AUTO_INCREMENT` | `Atencion.setId()`, `Atencion.leerCodigo()`, PK `id_atencion` |
| C6 | Estados en orden: Agendada, En atención, Alta clínica, Cerrada | `Atencion.ESTADOS` y tabla `estado_atencion` |
| R2 | Máximo 4 atenciones por paciente | `AtencionJdbcDAO.validarCapacidad()` |
| R3 | Máximo 12 limpiezas y 8 endodoncias no cerradas | `AtencionJdbcDAO.validarCapacidad()` |

Las reglas R2 y R3 se validan en la capa DAO, antes de insertar o actualizar. Las atenciones en
estado **Cerrada no consumen cupo** del tipo.

---

## 3. Estructura del proyecto

```
SonrisaIntegral/
├── pom.xml                         JavaFX + conector JDBC de MySQL
├── LEEME.txt                       instrucciones rápidas
├── README.md                       este documento
├── scripts/
│   └── sonrisaintegral_mysql.sql   base de datos, tablas y datos iniciales
└── src/main/
    ├── java/cl/duoc/sonrisaintegral/
    │   ├── Launcher.java, App.java          inicio de la aplicación
    │   ├── model/
    │   │   ├── Atencion.java                clase ABSTRACTA (superclase)
    │   │   ├── LimpiezaProfilaxis.java      subclase · implementa Arancelable
    │   │   ├── EndodonciaRestauracion.java  subclase · implementa Arancelable
    │   │   ├── Arancelable.java             INTERFAZ del recargo clínico
    │   │   └── Paciente.java                entidad relacionada (1:N)
    │   ├── dao/
    │   │   ├── AtencionDAO.java             INTERFAZ de acceso a datos
    │   │   ├── AtencionJdbcDAO.java         implementación JDBC
    │   │   └── PersistenciaException.java   excepción propia (checked)
    │   ├── conexion/
    │   │   └── ConexionBD.java              URL, usuario y clave de MySQL
    │   └── controller/
    │       ├── MainController.java          eventos, formulario y tabla
    │       └── PacienteFormController.java  ventana modal de registro de pacientes
    └── resources/cl/duoc/sonrisaintegral/view/
        ├── main-view.fxml                   ventana principal
        └── paciente-view.fxml               ventana secundaria «Registrar paciente»
```

---

## 4. Base de datos

El script `scripts/sonrisaintegral_mysql.sql` crea la base `sonrisaintegral` con estas tablas:

| Tabla | Función |
|---|---|
| `paciente` | Entidad relacionada. PK `rut`; `nombres`, `apellido_paterno` y `apellido_materno` (este último admite `NULL`); teléfono de 9 dígitos validado con `CHECK` |
| `tipo_atencion` | Catálogo: 1 = Limpieza / Profilaxis, 2 = Endodoncia / Restauración |
| `estado_atencion` | Catálogo: 1 = Agendada, 2 = En atención, 3 = Alta clínica, 4 = Cerrada |
| `atencion` | Una sola tabla para toda la jerarquía; `id_tipo` es el discriminador |

La tabla `atencion` usa **single table inheritance**, igual que `pelicula` en CineEstrella:

| Columnas | Clase |
|---|---|
| `id_atencion`, `rut_paciente`, `fecha_atencion`, `profesional`, `id_estado` | `Atencion` (comunes) |
| `cuadrantes`, `aplica_fluor` | `LimpiezaProfilaxis` (NULL en Endodoncia) |
| `conductos`, `radiografia_periapical` | `EndodonciaRestauracion` (NULL en Limpieza) |
| `id_tipo` | Discriminador: define qué subclase crear al leer |

Restricciones importantes:

- `id_atencion` es la PK `AUTO_INCREMENT`; la aplicación lo muestra como `ODO-` + cuatro dígitos
  y valida en Java que esté entre 1 y 9999 (MariaDB/MySQL no admiten `CHECK` sobre columnas
  autoincrementales).
- `rut_paciente` es FK hacia `paciente`.
- `id_tipo` e `id_estado` son FK hacia sus catálogos.
- `CHECK` impide cuadrantes fuera de 1–4 y conductos fuera de 1–6.
- `CHECK ck_atencion_tipo_datos` exige que las columnas propias correspondan al tipo.

---

## 5. Cómo ejecutarla

1. Ejecuta completo el script `scripts/sonrisaintegral_mysql.sql`.
2. Revisa los datos de conexión en `src/main/java/cl/duoc/sonrisaintegral/conexion/ConexionBD.java`.
   Por defecto usa `jdbc:mysql://localhost:3306/sonrisaintegral`, usuario `root` y clave vacía.
3. Abre el proyecto en IntelliJ como proyecto Maven y recarga las dependencias.
   También puedes usar `mvn javafx:run` si tienes Maven instalado.
4. Ejecuta la clase **`Launcher`**. No ejecutes `App` directamente: sin `module-info.java`
   JavaFX puede responder *JavaFX runtime components are missing*.

El script ya incluye pacientes de ejemplo. También puedes registrar uno nuevo con el botón
**Nuevo paciente…**: escribe RUT, nombres, apellidos y teléfono, y presiona **Guardar**.

> Si ya tenías la base creada con la versión anterior (columna `nombre_completo`), vuelve a
> ejecutar el script completo: la tabla `paciente` ahora separa nombres y apellidos.

---

## 6. Decisiones de diseño

### Herencia y polimorfismo

- `Atencion` es `abstract` porque no existe una atención "genérica": toda atención es de
  Limpieza o de Endodoncia.
- `calcularCostoBase()` es abstracto: cada subclase conoce su propia fórmula.
- `calcularCostoEstimado()` se escribe una sola vez en la superclase y suma el costo base más
  el recargo clínico. La tabla llama a ese método sin saber qué subclase tiene cada fila.

### Interfaz `Arancelable`

Declara el contrato del recargo clínico:

```java
public interface Arancelable {
    double calcularRecargoClinico();
    String getDetalleRecargo();
}
```

Ambos tipos la implementan, pero cada uno decide su adicional: flúor o radiografía.

### Estados como texto

Los estados no usan `enum`. Se guardan como texto y sus valores válidos están en una lista
en orden dentro de `Atencion`:

```java
public static final List<String> ESTADOS = List.of(
        ESTADO_AGENDADA, ESTADO_EN_ATENCION, ESTADO_ALTA_CLINICA, ESTADO_CERRADA);
```

El ComboBox se llena con esa lista y el `setEstado()` rechaza cualquier valor que no esté en
ella. En la base de datos, los ids 1 a 4 del catálogo `estado_atencion` coinciden con ese orden.

### DAO e interfaz de persistencia

El controlador declara `AtencionDAO`, no la clase JDBC. La única línea que menciona MySQL está
en `ConexionBD` y en `AtencionJdbcDAO`. Si mañana se cambiara el motor, bastaría con crear otra
implementación de la interfaz. Los métodos `obtenerPacientes()` e `insertarPaciente()` también
viven en `AtencionDAO`, porque el paciente es la entidad relacionada con la atención.

### Validaciones en el modelo

Los constructores usan los `set`, y los `set` validan. Por eso no puede existir un objeto con
datos inválidos, ni siquiera recién construido. El controlador solo valida lo que el modelo no
puede saber: que se haya elegido una opción o que el texto sea un número entero.

### Reglas de capacidad

`AtencionJdbcDAO.validarCapacidad()` cuenta antes de guardar:

- atenciones del paciente (máximo 4);
- atenciones no cerradas del mismo tipo (máximo 12 limpiezas u 8 endodoncias).

En una actualización se excluye la propia atención del conteo. Los mensajes explican el motivo
y se muestran en el área de mensajes de la ventana.

---

## 7. Datos de ejemplo

| Código | Paciente | Tipo | Estado | Cálculo | Costo |
|---|---|---|---|---|---|
| ODO-1024 | María González | Limpieza, 3 cuadrantes + flúor | Alta clínica | 28.000 × 3 + 6.000 | $90.000 |
| ODO-2058 | Pedro Ramírez | Endodoncia, 2 conductos + radiografía | En atención | 55.000 + 18.000 × 2 + 12.000 | $103.000 |
| ODO-3071 | Camila Torres | Limpieza, 1 cuadrante | Agendada | 28.000 × 1 | $28.000 |
| ODO-4102 | Jorge Muñoz | Endodoncia, 4 conductos | Cerrada | 55.000 + 18.000 × 4 | $127.000 |
| ODO-5199 | Valentina Rojas | Limpieza, 2 cuadrantes | Alta clínica | 28.000 × 2 | $56.000 |

---

## 8. Para seguir practicando

1. Agrega un tercer tipo de atención (por ejemplo, **Ortodoncia**) con sus propios datos y su
   propia fórmula. ¿Qué archivos cambian y cuáles no?
2. Agrega una búsqueda de atenciones por RUT de paciente.
3. Muestra un resumen de cupos disponibles por tipo antes de registrar.
4. Agrega un historial de atenciones por paciente.
5. Implementa la confirmación antes de eliminar una atención.
6. Agrega la edición y eliminación de pacientes (hoy solo se pueden registrar y listar).
