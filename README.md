# IPC Project

Prototipo JavaFX para gestionar las reservas de un restaurante (Tema 3).

## Requisitos

- JDK 21 y JavaFX SDK 22.0.1
- Apache NetBeans 26
- Scene Builder 22 (opcional, para editar los archivos FXML)

## Cómo ejecutar

1. En NetBeans, `File › Open Project` y elige la carpeta del repositorio (`IPC-Project`).
2. Si NetBeans avisa de una librería que falta, crea en `Tools › Libraries` una librería llamada `JAVAFX` con los `.jar` de la carpeta `lib` del JavaFX SDK y asígnala al proyecto (`Properties › Libraries`). El proyecto ya pasa `--add-modules javafx.controls,javafx.fxml` a la máquina virtual.
3. Pulsa `Run Project` (F6). La clase principal es `javafxmlapplication.JavaFXMLApplication`.
4. En la pantalla inicial elige «Cliente» (ventana de móvil) o «Encargado» (ventana de escritorio).

La aplicación lee y guarda los datos en `data/`, así que hay que ejecutarla con la carpeta del proyecto como carpeta de trabajo (es lo que hace NetBeans por defecto).

## Organización

- `views/inicio/`: selección de interfaz.
- `views/cliente/`: pantallas de la parte cliente, simulada en una ventana de móvil.
- `views/encargado/`: plano de sala, reservas, lista de espera y configuración.
- Cada pantalla tiene su FXML, controlador y CSS. Los estilos comunes están en `shared/ui/styles/common.css`.
- `shared/model/`: objetos que se usarán en las dos partes.
- `shared/service/`: lógica común (disponibilidad de mesas, reservas, lista de espera, señal, pago simulado e identificación del cliente).
- `data/DataRepository.java`: contrato para cargar y guardar datos. Los repositorios CSV persisten mesas, reservas, clientes, turnos, lista de espera y política de señal.
- `data/` (en la raíz del proyecto): ficheros CSV separados por `;`.

La aplicación inicia con la selección entre cliente y encargado. El menú horizontal del encargado abre el plano de sala, reservas, lista de espera y configuración; el historial se abre desde Reservas. No se usa servidor ni base de datos.

## Datos

Los datos se guardan en la carpeta `data/` de la raíz del proyecto. Al ejecutar desde NetBeans, la carpeta de trabajo es la del proyecto, así que la aplicación los encuentra sin configurar nada.

- `data/mesas.csv`: `id;zona;capacidad;activa;componentes;descripcion;vigenteDesde;vigenteHasta`. `componentes` identifica una mesa unida (`M1|M2`); las fechas de vigencia son inclusivas. Si `vigenteHasta` está vacío, la unión se mantiene hasta eliminarla; las mesas originales se pueden usar fuera de ese periodo. `descripcion` guarda notas sobre cada mesa.
- `data/reservas.csv`: `codigo;nombre;telefono;fecha;hora;comensales;zona;canal;estado;mesa;observaciones`. La mesa va vacía si la reserva no tiene mesa, y dos mesas unidas se guardan como `M3+M4`.
- `data/clientes.csv`, `data/listaespera.csv`, `data/senal.csv` y `data/turnos.csv`: datos de clientes, lista de espera, políticas de señal y turnos.

Los datos actuales son ficticios y están preparados para probar un restaurante de 20 mesas, sus dos zonas, turnos, reservas, lista de espera y política de señal. Hay reservas y solicitudes de lista de espera de ejemplo para todos los días del 19 de diciembre de 2026 al 31 de enero de 2027, así que el plano y las listas tienen datos el día que se abra la aplicación.

## Parte 1: Aplicación del cliente

Pantallas en `views/cliente/` (`inicio/`, `reserva/`, `pago/`, `misreservas/` y `dialogos/`). La parte cliente se abre en una ventana con tamaño de móvil (430 × 844).

**Cómo probarla:** elige «Cliente» en la pantalla inicial. Para «Mis reservas» se puede usar un cliente de los datos de ejemplo, por ejemplo el teléfono `612345001`; el SMS es simulado y la ventana muestra el código que habría llegado.

**Qué hace:**

- «Reservar»: el cliente elige fecha, turno (los de `turnos.csv`), hora libre de ese turno y comensales, y escribe nombre, teléfono y correo. Se le indica la señal si corresponde según la política de `senal.csv`. La mesa se asigna automáticamente con `AvailabilityService`.
- «Pago de señal»: método de pago, datos de la tarjeta (simulados, se validan pero no se guardan) y aceptación de las condiciones de cancelación y devolución. Después se muestra la confirmación con el código de reserva y el resumen. Si la reserva no necesita señal, se pasa directamente a la confirmación.
- «Sin espacio libre»: si no queda mesa, se ofrecen otros horarios libres de ese día o apuntarse a la lista de espera.
- «Mis reservas»: el cliente se identifica con su teléfono y el código recibido por SMS (válido 5 minutos, 3 intentos). Ve sus reservas actuales e historial, y sus solicitudes de lista de espera, cada una con su estado.
- «Mi reserva»: muestra los datos de una reserva confirmada y permite modificar fecha, hora o comensales, comprobando de nuevo la disponibilidad, o cancelarla. Al cancelar, se dice si la señal se devuelve según el plazo de la política.
- «Lista de espera»: muestra la posición de la solicitud y permite quitarse de la lista.
- «Aviso de espacio libre»: cuando se libera una mesa compatible con una solicitud, al abrir la aplicación aparece el aviso con la mesa y el tiempo para responder (10 minutos), con «Sí», «No» y «Más tarde». Si acepta, pasa por el pago de la señal si corresponde y la solicitud se convierte en reserva confirmada.
- Los cambios se guardan en `data/reservas.csv`, `data/listaespera.csv` y `data/clientes.csv`.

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

- «Consultar lista de reservas»: filtros independientes de rango de fechas, turno, nombre, teléfono, código, zona, canal y estado. Las reservas confirmadas que llevan 15 minutos o más sin llegar se destacan; las canceladas y no presentadas salen en gris. Los botones «Ver y modificar», «Cancelar reserva» e «Historial cliente» se activan al seleccionar una reserva. A la derecha, el resumen de reservas por hora.
- «Añadir reserva» y «Ver y modificar reserva» (ventana emergente, el mismo formulario con los datos rellenos): el teléfono de un cliente conocido rellena su nombre y su correo; la mesa solo ofrece las libres para ese día, turno, personas y zona (usa `AvailabilityService`, también parejas y uniones configuradas vigentes); la señal se calcula con la política de `senal.csv`. Si no queda ninguna mesa, avisa para revisar el plano antes de ofrecer apuntarse a la lista de espera. Los cambios se confirman mostrando lo que cambia.
- El estado solo se cambia desde «Ver y modificar reserva»: «Marcar llegada» y «Marcar no presentado» (se activa a los 30 minutos de la hora de la reserva). Al cancelar o marcar no presentado, avisa de cuántas solicitudes de la lista de espera caben en las mesas libres y ofrece ir a la lista.
- «Consultar historial»: reservas de un cliente buscando por teléfono o por código, con el total de no presentados y cancelaciones, y filtro por periodo. Solo consulta.
- «Gestionar lista de espera»: filtros independientes de rango de fechas, turno, nombre, teléfono, zona y estado; solicitudes ordenadas por momento de inscripción, mesas libres del turno y ★ en las que caben. «Quitar de la lista» y «Dar mesa» se activan al seleccionar una solicitud. «Dar mesa» pide confirmación, crea la reserva confirmada con la mesa elegida, quita la solicitud y abre la reserva.
- Los cambios se guardan en `data/reservas.csv`, `data/listaespera.csv` y `data/clientes.csv`.

## Parte 4: Configuración del restaurante

**Cómo probarla:** abre «Encargado» en la pantalla inicial y selecciona «Configuración».

En `views/encargado/configuracion/` se administran mesas por zona (incluidas notas, estado y reservas/ofertas activas), uniones de mesas de la misma zona con rango de fechas, turnos y política de señal. Los turnos con días compartidos no pueden solaparse. Los datos se guardan en `data/mesas.csv`, `data/turnos.csv` y `data/senal.csv`.

## Uso de herramientas de IA

- **Parte 1:** se ha usado Claude como asistente de programación para las pantallas y diálogos del cliente (todos los ficheros de `views/cliente/`). El diseño sigue el prototipo, el diagrama de contenidos y los casos de uso del cliente de la entrega 2. El código usa los modelos, los ficheros CSV y los servicios comunes del grupo, y se ha revisado y probado en NetBeans.
- **Parte 2:** se ha usado Claude como asistente de programación en estas partes: `shared/model/DiningTable.java` y `shared/model/Reservation.java`, `data/CsvSupport.java`, `data/CsvTableRepository.java` y `data/CsvReservationRepository.java`, los ficheros de prueba de `data/` y todos los ficheros de `views/encargado/planosala/`. El diseño de la pantalla sigue el prototipo y los casos de uso de la entrega 2 del grupo. El código se ha revisado y probado en NetBeans.
- **Parte 3:** se ha usado Claude como asistente de programación en todos los ficheros de `views/encargado/reservas/`, `views/encargado/historial/` y `views/encargado/listaespera/`. El diseño de las pantallas sigue el diagrama de contenidos, el prototipo y las correcciones de la evaluación de la entrega 2. El código usa los modelos, los ficheros CSV y los servicios comunes del grupo.
- **Parte 4:** se ha usado GPT-6 Luna (modo agéntico mediante OpenCode) como asistente de programación en todos los ficheros relacionados con la Parte 4, guiado por el autor, las decisiones se han tomado por el autor, el modelo de IA se ha encargado de su implementación y verificación. El código usa los modelos, ficheros CSV y servicios comunes del grupo.
