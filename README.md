# IPC Project

Prototipo JavaFX para gestionar las reservas de un restaurante (Tema 3).

## Requisitos

- JDK 21 y JavaFX SDK 22.0.1
- Apache NetBeans 26
- Scene Builder 22 (opcional, para editar los archivos FXML)

## Organización

- `views/inicio/`: selección de interfaz.
- `views/cliente/`: pantallas de la parte cliente, simulada en una ventana de móvil.
- `views/encargado/`: plano de sala, reservas, lista de espera y configuración.
- Cada pantalla tiene su FXML, controlador y CSS. Los estilos comunes están en `shared/ui/styles/common.css`.
- `shared/model/`: objetos que se usarán en las dos partes.
- `shared/ui/components/`: componentes FXML reutilizables.
- `data/DataRepository.java`: contrato para cargar y guardar datos. `CsvTableRepository` y `CsvReservationRepository` lo implementan con CSV.
- `data/` (en la raíz del proyecto): ficheros de datos `mesas.csv` y `reservas.csv`, separados por `;`.

La aplicación inicia con la selección entre cliente y encargado. El menú horizontal del encargado abre el plano de sala, reservas, lista de espera y configuración; el historial se abre desde Reservas. No se usa servidor ni base de datos.

## Datos

Los datos se guardan en la carpeta `data/` de la raíz del proyecto. Al ejecutar desde NetBeans, la carpeta de trabajo es la del proyecto, así que la aplicación los encuentra sin configurar nada.

- `data/mesas.csv`: `id;zona;capacidad;unibleCon;activa`. Las mesas con las que se puede unir se separan con `|` (por ejemplo, `M4`).
- `data/reservas.csv`: `codigo;nombre;telefono;fecha;hora;comensales;zona;canal;estado;mesa;observaciones`. La mesa va vacía si la reserva no tiene mesa, y dos mesas unidas se guardan como `M3+M4`.
- `data/clientes.csv`, `data/listaespera.csv`, `data/senal.csv` y `data/turnos.csv`: datos de clientes, lista de espera, políticas de señal y turnos.

Los datos actuales son de prueba (18 de diciembre de 2026). Se sustituirán por el fichero de ejemplo del profesor.

## Parte 2: Plano de sala y asignación de mesas

Pantalla en `views/encargado/planosala/` (`PlanoSala.fxml`, `PlanoSalaController.java` y `plano-sala.css`).

**Cómo probarla:** abre «Encargado» en la pantalla inicial y selecciona «Plano de sala».

**Qué hace:**

- Plano con las mesas de Interior y Terraza en el día y el turno elegidos (comida antes de las 17:00, cena después), con filtro por zona.
- Estado de cada mesa con letra y estilo, no solo con color: L libre, R reservada, O ocupada (rayada) y C conflicto. La leyenda está siempre visible.
- Panel «Reservas del turno»: lista ordenada por hora, buscador por nombre, teléfono o código, y reservas sin mesa destacadas. El botón cambia de «Asignar mesa» a «Cambiar de mesa» si la reserva ya tiene mesa.
- Panel «Detalle de mesa»: aforo, zona, estado, mesas con las que se puede unir y reserva asignada, con los botones «Asignar reserva» o «Cambiar de mesa» y «Liberar mesa».
- «Elegir mesa»: marca con borde discontinuo las mesas libres con aforo suficiente, o las parejas que se pueden unir, y pide confirmación con la mesa anterior y la nueva.
- «Aviso de conflicto»: si la mesa ya está asignada, dice a quién y propone hasta tres alternativas («Asignar T3»). Primero salen las de la zona pedida.
- Los cambios se guardan en `data/reservas.csv`.

## Parte 3: Gestión de reservas y lista de espera

Pantallas en `views/encargado/reservas/`, `views/encargado/historial/` y `views/encargado/listaespera/`.

**Cómo probarla:** abre «Encargado» en la pantalla inicial y selecciona «Reservas» o «Lista de espera». El historial se abre desde «Historial cliente» en Reservas.

**Qué hace:**

- «Consultar lista de reservas»: reservas del día y turno elegidos, ordenadas por hora, con buscador por teléfono o código. Las reservas confirmadas que llevan 15 minutos o más sin llegar se destacan; las canceladas y no presentadas salen en gris. Los botones «Ver y modificar», «Cancelar reserva» e «Historial cliente» se activan al seleccionar una reserva. A la derecha, el resumen de reservas por hora.
- «Añadir reserva» y «Ver y modificar reserva» (ventana emergente, el mismo formulario con los datos rellenos): el teléfono de un cliente conocido rellena su nombre y su correo; la mesa solo ofrece las libres para ese día, turno, personas y zona (usa `AvailabilityService`, también parejas de mesas unidas); la señal se calcula con la política de `senal.csv`. Si no queda ninguna mesa, ofrece apuntar al cliente en la lista de espera. Los cambios se confirman mostrando lo que cambia.
- El estado solo se cambia desde «Ver y modificar reserva»: «Marcar llegada» y «Marcar no presentado» (se activa a los 30 minutos de la hora de la reserva). Al cancelar o marcar no presentado, avisa de cuántas solicitudes de la lista de espera caben en las mesas libres y ofrece ir a la lista.
- «Consultar historial»: reservas de un cliente buscando por teléfono o por código, con el total de no presentados y cancelaciones, y filtro por periodo. Solo consulta.
- «Gestionar lista de espera»: solicitudes del día y turno por orden de llegada, mesas libres del turno y ★ en las que caben. «Quitar de la lista» y «Dar mesa» se activan al seleccionar una solicitud. «Dar mesa» pide confirmación, crea la reserva confirmada con la mesa elegida, quita la solicitud y abre la reserva.
- Los cambios se guardan en `data/reservas.csv`, `data/listaespera.csv` y `data/clientes.csv`.

## Uso de herramientas de IA

- **Parte 2:** se ha usado Claude como asistente de programación en estas partes: `shared/model/DiningTable.java` y `shared/model/Reservation.java`, `data/CsvSupport.java`, `data/CsvTableRepository.java` y `data/CsvReservationRepository.java`, los ficheros de prueba de `data/` y todos los ficheros de `views/encargado/planosala/`. El diseño de la pantalla sigue el prototipo y los casos de uso de la entrega 2 del grupo. El código se ha revisado y probado en NetBeans.
- **Parte 3:** se ha usado Claude como asistente de programación en todos los ficheros de `views/encargado/reservas/`, `views/encargado/historial/` y `views/encargado/listaespera/`. El diseño de las pantallas sigue el diagrama de contenidos, el prototipo y las correcciones de la evaluación de la entrega 2. El código usa los modelos, los ficheros CSV y los servicios comunes del grupo.
