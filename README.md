# AVL Market

Aplicación académica de inventario para el curso Estructura de Datos de la Universidad Latina de Costa Rica. El índice principal del inventario es un árbol AVL propio, sin estructuras ordenadas de biblioteca.

## Estado

**M06.3 completado:** núcleo AVL verificado y suite de pruebas ampliada a 88 pruebas, todas aprobadas. La interfaz gráfica JavaFX todavía no existe (M07). Los datos se mantienen solo en memoria, sin persistencia.

| Componente | Estado |
|---|---|
| `model.Product` | Producto inmutable (`record`): código `int` positivo e inmutable, precio `BigDecimal` en CRC con un máximo de 2 decimales, cantidad ≥ 0 |
| `validation.ProductValidator` | Validación y conversión de entradas textuales con mensajes en español. Rechaza la notación científica |
| `structure.AvlTree` | Inserción, búsqueda, eliminación (sucesor inorden), actualización comercial, rotaciones LL/RR/LR/RL, recorridos, snapshot inmutable, contador de rotaciones elementales y verificación integral |
| Servicio, estadísticas e interfaz | Pendientes (M07) |

## Tecnología

- Java 21 (JDK 21.0.12.1)
- Maven Wrapper (Maven 3.9.11)
- JUnit Jupiter 5.11.4
- JavaFX Controls 21.0.6 (preparado para la interfaz)

## Requisitos y ejecución de pruebas

Se necesita un JDK 21. Si el `java` del sistema no es la versión 21, configúralo solo en la sesión actual de PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Desde la raíz del proyecto:

```powershell
.\mvnw.cmd -v
.\mvnw.cmd clean test
```

Resultado esperado: `Tests run: 88, Failures: 0, Errors: 0, Skipped: 0` y `BUILD SUCCESS`.

## Estructura

```
src/main/java/com/avlmarket/
  model/        Product
  validation/   ProductValidator
  structure/    AvlTree, AvlNode (interno), AvlNodeSnapshot, AvlVerificationResult
src/main/resources/
  assets/       iconos, branding y decoración del paquete gráfico
  css/          theme.css (tema JavaFX inicial)
src/test/java/  pruebas unitarias, diferenciales, de corrupción y de arquitectura
docs/
  auditorias/   informes M06.1, M06.2 y M06.3
  mockups/      referencias visuales (00-referencia-oficial.png es la principal)
  assets/       README y manifiesto del paquete gráfico
```

## Convenciones del AVL

- Altura del árbol vacío: 0. Altura de una hoja: 1. Factor de balance = altura izquierda − altura derecha, dentro de {−1, 0, +1}.
- Una rotación doble cuenta como dos rotaciones elementales.
- Búsqueda, inserción, eliminación y actualización: O(log n). Recorridos, snapshot y verificación: O(n).

## Roadmap

- M06.1: fundación, modelo y validaciones. Completado
- M06.2: núcleo AVL. Completado
- M06.3: aseguramiento de calidad del núcleo. Completado (ver `docs/auditorias/M06.3-CORE-QA-REPORT.md`)
- M07.1 a M07.5: AppShell y sidebar, inventario y CRUD, visualizador, dashboard y estadísticas, laboratorio
- M08 y M09: pruebas integrales, evidencias y entrega

Repositorio: https://github.com/chrisborg47/AVL-Market
