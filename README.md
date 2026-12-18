# IPC Project

Prototipo JavaFX para gestionar las reservas de un restaurante (Tema 3).

## Requisitos

- JDK 21 y JavaFX SDK 22
- Apache NetBeans 26
- Scene Builder 22 (opcional, para editar los archivos FXML)

## Organización

- `views/cliente/`: pantallas de la parte cliente, simulada en una ventana de móvil.
- `views/encargado/`: plano de sala, reservas, lista de espera y configuración.
- Cada pantalla tiene su FXML, controlador y CSS. Los estilos comunes están en `shared/ui/styles/common.css`.
- `shared/model/`: objetos que se usarán en las dos partes.
- `shared/ui/components/`: componentes FXML reutilizables.
- `data/DataRepository.java`: contrato para cargar y guardar datos. `CsvTableRepository` y `CsvReservationRepository` lo implementan con CSV.
- `data/` (en la raíz del proyecto): ficheros de datos `mesas.csv` y `reservas.csv`, separados por `;`.

La idea es tener una sola aplicación con una parte para clientes y otra para el encargado. De momento, las pantallas nuevas son esqueletos y todavía no están conectadas a la ventana inicial. No se usará servidor ni base de datos; para la versión final, los datos se leerán y guardarán en archivos CSV o JSON.

## Datos

Los datos se guardan en la carpeta `data/` de la raíz del proyecto. Al ejecutar desde NetBeans, la carpeta de trabajo es la del proyecto, así que la aplicación los encuentra sin configurar nada.

- `data/mesas.csv`: `id;zona;capacidad;unibleCon;activa`. Las mesas con las que se puede unir se separan con `|` (por ejemplo, `M4`).
- `data/reservas.csv`: `codigo;nombre;telefono;fecha;hora;comensales;zona;canal;estado;mesa;observaciones`. La mesa va vacía si la reserva no tiene mesa, y dos mesas unidas se guardan como `M3+M4`.

Los datos actuales son de prueba (18 de diciembre de 2026). Se sustituirán por el fichero de ejemplo del profesor.

## Parte 2: Plano de sala y asignación de mesas

Pantalla en `views/encargado/planosala/` (`PlanoSala.fxml`, `PlanoSalaController.java` y `plano-sala.css`).

**Cómo probarla:** mientras la ventana principal no enlace con las pantallas, se abre con el lanzador provisional `PruebaPlanoSala.java`. En NetBeans: clic derecho en el archivo › *Run File* (Mayús+F6).

**Qué hace:**

- Plano con las mesas de Interior y Terraza en el día y el turno elegidos (comida antes de las 17:00, cena después), con filtro por zona.
- Estado de cada mesa con letra y estilo, no solo con color: L libre, R reservada, O ocupada (rayada) y C conflicto. La leyenda está siempre visible.
- Panel «Reservas del turno»: lista ordenada por hora, buscador por nombre, teléfono o código, y reservas sin mesa destacadas. El botón cambia de «Asignar mesa» a «Cambiar de mesa» si la reserva ya tiene mesa.
- Panel «Detalle de mesa»: aforo, zona, estado, mesas con las que se puede unir y reserva asignada, con los botones «Asignar reserva» o «Cambiar de mesa» y «Liberar mesa».
- «Elegir mesa»: marca con borde discontinuo las mesas libres con aforo suficiente, o las parejas que se pueden unir, y pide confirmación con la mesa anterior y la nueva.
- «Aviso de conflicto»: si la mesa ya está asignada, dice a quién y propone hasta tres alternativas («Asignar T3»). Primero salen las de la zona pedida.
- Los cambios se guardan en `data/reservas.csv`.

## Uso de herramientas de IA

- **Parte 2 (Maria Alegre):** se ha usado Claude (Anthropic) como asistente de programación en estas partes: `shared/model/DiningTable.java` y `shared/model/Reservation.java`, `data/CsvSupport.java`, `data/CsvTableRepository.java` y `data/CsvReservationRepository.java`, los ficheros de prueba de `data/` y todos los ficheros de `views/encargado/planosala/`. El diseño de la pantalla sigue el prototipo y los casos de uso de la entrega 2 del grupo. El código se ha revisado y probado en NetBeans.
