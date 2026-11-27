# AVL Market

Aplicación académica de inventario para el curso Estructura de Datos de la Universidad Latina de Costa Rica. El índice principal del inventario es un árbol AVL propio, sin estructuras ordenadas de biblioteca. Interfaz JavaFX en español y precios en colones (₡).

## Estado

**M07.4 completado:** aplicación JavaFX con AppShell y sidebar únicos; CRUD real sobre el AVL; visualizador del árbol con recorridos y verificación integral; Dashboard y estadísticas calculadas con datos reales. La suite automatizada tiene 148 pruebas, todas aprobadas.

| Módulo | Estado |
|---|---|
| Dashboard | Vista inicial: cuatro indicadores reales, resumen del AVL, acciones rápidas y aviso de memoria temporal |
| Inventario | Tabla en recorrido inorden, badges de disponibilidad, Editar y Eliminar con confirmación |
| Registrar | Formulario validado con errores por campo |
| Buscar | Búsqueda por código en el AVL, con acciones Actualizar y Eliminar |
| Árbol AVL | Dibujo del árbol real (código, altura y FB por nodo), zoom, inspector, recorridos paso a paso y verificación integral |
| Estadísticas | EST-01 a EST-08: comerciales (productos, unidades, agotados, valor en ₡) y estructurales (altura, nodos, balance, rotaciones) |
| Laboratorio | Pendiente (M07.5). Se muestra como contenedor identificado |

Bajo el contenido, una barra de resultados con espacio propio informa del resultado de la última operación sin tapar nada.

**El inventario es temporal:** la aplicación inicia vacía y los datos se pierden al cerrarla. No hay base de datos, archivos de datos, autenticación ni guardado automático.

## Requisitos

- **Windows 10 u 11 con escritorio:** JavaFX necesita una pantalla.
- **JDK 21:** el proyecto se verificó con 21.0.12.1.
- **Conexión a Internet en la primera ejecución:** el Maven Wrapper descarga Maven 3.9.11, JavaFX 21.0.6 y el plugin `javafx-maven-plugin`.

Si el `java` del sistema no es la versión 21, configúralo **solo para la sesión actual** de PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Comprueba la versión (debe indicar Java 21):

```powershell
.\mvnw.cmd -v
```

## Ejecutar la aplicación

Desde la raíz del proyecto:

```powershell
.\mvnw.cmd javafx:run
```

El comando compila el proyecto y abre la ventana principal: 1440×900, o el área disponible de la pantalla si es menor, con un mínimo de 1100×700. Al cerrar la ventana, Maven termina con `BUILD SUCCESS`.

Si usas un IDE, la clase principal es `com.avlmarket.Launcher`.

## Ejecutar las pruebas

```powershell
.\mvnw.cmd clean test
```

Resultado esperado: `Tests run: 148, Failures: 0, Errors: 0, Skipped: 0` y `BUILD SUCCESS`.

### Pruebas gráficas y evidencias (opcional)

`M071ShellEvidence`, `M072CrudEvidence`, `M073TreeEvidence` y `M074StatisticsEvidence` (en `src/test/java/com/avlmarket/ui/evidence`) abren la aplicación real, la manejan con sus propios controles, comprueban los resultados y guardan capturas en `docs/evidencias/`. No forman parte de `mvn test`, porque necesitan escritorio. Para ejecutarlas:

```powershell
.\mvnw.cmd test-compile
$fx = "$env:USERPROFILE\.m2\repository\org\openjfx"
$mp = (@("javafx-base","javafx-graphics","javafx-controls") | ForEach-Object { "$fx\$_\21.0.6\$_-21.0.6-win.jar" }) -join ";"
java --module-path $mp --add-modules javafx.controls -cp "target\classes;target\test-classes" com.avlmarket.ui.evidence.M072CrudEvidence
```

Los datos que registran existen solo durante esa ejecución. Añade `-Devidence.dir=target\evidence-regression` antes de `--module-path` para repetirlos sin sobrescribir las evidencias de `docs/`.

### Verificación manual sugerida

1. Ejecuta `.\mvnw.cmd javafx:run` y comprueba que la aplicación inicia en Dashboard con el aviso de inventario temporal.
2. En Registrar, intenta guardar con datos inválidos (por ejemplo código `12a`, nombre vacío y precio `1E+3`). Cada campo debe mostrar su error y el inventario no debe cambiar.
3. Registra varios productos en desorden y comprueba en Inventario que aparecen ordenados por código. Una cantidad `0` debe mostrarse como "Agotado".
4. Busca un código existente y otro inexistente.
5. Actualiza un producto: el código está bloqueado y Cancelar no cambia nada.
6. Elimina un producto: Cancelar lo conserva; Eliminar lo quita y actualiza Inventario y Buscar.
7. Cierra y vuelve a abrir la aplicación: el inventario debe estar vacío.

## Arquitectura

```
src/main/java/com/avlmarket/
  Launcher                 lanzador para IDE
  model/                   Product (record inmutable)
  validation/              ProductValidator (reglas y conversión de texto)
  structure/               AvlTree, AvlNode (interno), AvlNodeSnapshot, AvlVerificationResult
  service/                 InventoryService (único AvlTree comercial), StatisticsService, eventos y excepciones
  ui/                      AvlMarketApp (JavaFX)
    shell/                 AppShell, Sidebar, AppHeader, View
    common/                Assets, Ui, Formats, Toasts (barra de resultados), Modals, MetricCard, MetricGrid
    tree/                  TreeLayout (distribución sin JavaFX), TreeCanvas, TreeVisualizerView, TraversalPlayer
    view/                  Dashboard, Inventario, Registrar, Buscar, Estadísticas, formulario y acciones
src/main/resources/
  assets/                  iconos, branding, decoración e ilustraciones originales
  css/theme.css            tema JavaFX (paleta opción 2)
docs/
  auditorias/              informes M06.1 a M06.3 y M07.1 a M07.4
  evidencias/              capturas reales y registros de verificación (m07.1 a m07.4)
  mockups/                 referencias visuales (00-referencia-oficial.png es la principal)
```

Las capas `model`, `validation`, `structure` y `service` no dependen de JavaFX. La interfaz accede al inventario solo a través de `InventoryService`. `ArchitectureRulesTest` verifica automáticamente estas reglas.

## Convenciones del AVL

- La altura del árbol vacío es 0 y la de una hoja es 1.
- Factor de balance = altura izquierda − altura derecha, dentro de {−1, 0, +1}.
- Una rotación doble cuenta como dos rotaciones elementales.
- Complejidad: búsqueda, inserción, eliminación y actualización en O(log n); recorridos, snapshot y verificación en O(n).

## Roadmap

- M06.1 a M06.3: fundación, núcleo AVL y aseguramiento de calidad. Completados
- M07.1: fundación JavaFX, AppShell e identidad visual. Completado
- M07.2: capa de servicio, inventario y CRUD. Completado
- M07.3: visualizador AVL, recorridos y verificación integral. Completado
- M07.4: Dashboard y estadísticas. Completado
- M07.5: laboratorio de pruebas
- M08 y M09: pruebas integrales, evidencias y entrega

Repositorio: https://github.com/chrisborg47/AVL-Market
