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
- `data/DataRepository.java`: contrato para cargar y guardar datos; todavía no tiene una implementación.

La idea es tener una sola aplicación con una parte para clientes y otra para el encargado. De momento, las pantallas nuevas son esqueletos y todavía no están conectadas a la ventana inicial. No se usará servidor ni base de datos; para la versión final, los datos se leerán y guardarán en archivos CSV o JSON.
