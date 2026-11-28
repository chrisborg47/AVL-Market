# AVL Market - Registro retrospectivo de desarrollo asistido por IA

## Propósito y alcance

Esta es una síntesis verificable del uso de IA; no reproduce conversaciones privadas ni atribuye decisiones humanas no documentadas. Las fuentes técnicas son los informes de `docs/auditorias/`, los registros de `docs/evidencias/`, el historial Git y los artefactos del proyecto.

## Participantes y contribuciones reales

| Participante | Contribución verificable |
|---|---|
| Estudiante | Responsable del proyecto, aprobó milestones, escogió opción visual 2, publicó los cuatro commits históricos y autorizó la consolidación M08. |
| ChatGPT GPT-6.2 | Ingeniería de requerimientos, entrevista, UML, decisiones de alcance, identidad visual, planificación y ampliaciones del documento académico. |
| Codex Terra 5.6 | Auditoría M06.0, fundación Maven/modelo/validación M06.1 y núcleo AVL original M06.2, con informes y pruebas iniciales. |
| Claude Code Opus 5.5 | Auditoría y ampliación de pruebas M06.3; JavaFX, CRUD, visualizador, estadísticas, laboratorio y campaña M08. |

## Uso crítico y correcciones verificables

| Tema | Uso de IA y verificación humana/técnica | Evidencia |
|---|---|---|
| Entorno Java | Se detectó que PATH no apuntaba de forma fiable al JDK 21; se usó `JAVA_HOME` solo por sesión, sin modificar Windows globalmente. | Informes M06.1/M08 y `m08-final/regresion/mvnw-version.txt`. |
| Maven ausente | Se configuró Maven Wrapper reproducible, en vez de depender de Maven global. | `mvnw`, `.mvn/wrapper/` y M06.1. |
| Dinero y validación | Se rechazó `double`; `Product` usa `BigDecimal`, precio positivo de hasta dos decimales y validación centralizada. | Pruebas `ProductValidator*Test`, CP-05, E05. |
| Notación científica | La validación textual rechaza entradas como `1E+3`; fue comprobada desde el formulario real. | E05 e informe M08, sección de reglas de negocio. |
| Signos y tipos | Se corrigieron/validaron códigos positivos y cantidades enteras no negativas; cantidad cero significa agotado. | `ProductValidator*Test`, E05 y E15. |
| Mockups discrepantes | Se trató `00-referencia-oficial.png` como opción 2 canónica; cifras y sidebars secundarios se usaron solo como referencia, no como datos o controles. | README del paquete, M06.0 y recursos en `docs/mockups/`. |
| Notificaciones | La interfaz reservó espacio para el resultado de operaciones, evitando que ocultara contenido. | README y evidencias CRUD M07/M08. |
| Zoom y cabeceras | La inspección visual reveló recortes de controles/títulos; se reorganizaron controles sin alterar el AVL. | Commit M08 de UI y X01. |
| Redimensionamiento | La auditoría a 1100×700 detectó cuatro defectos: Inventario, Árbol, Estadísticas y Laboratorio. Se corrigieron con mínimos coherentes y `FlowPane`. | Informe M08, sección 12; X01 y registros de regresión. |
| JavaFX `Task` | El laboratorio se ajustó para no enlazar progreso de forma incompatible con el ciclo de vida de `Task`; los escenarios corren aislados y sin bloquear UI. | `LaboratoryView`, pruebas M07.5 y E23. |
| Detector de truncamiento | El detector inicial no bastaba por sí solo; se complementó con medición de anchos, auditoría de botones e inspección de imágenes. | Informe M08, D4 y `M08IntegrationEvidence`. |
| Hotfix M09 guiado por aceptación | La aceptación manual detectó scroll vertical insuficiente y pan poco fiable. Se investigó sin tocar el AVL: el ajuste vertical comprimía la página y el pan nativo no trataba de forma segura el contenido escalado. Se añadieron scroll exterior, pan condicionado a overflow y una evidencia focalizada 6/6. | `M09-VISUALIZER-HOTFIX-REPORT.md`, `M09VisualizerHotfixEvidence`, `docs/evidencias/m09-hotfix/`. |

## Control de calidad aplicado

Las propuestas generadas fueron contrastadas con JUnit, reglas de arquitectura, revisión de diffs y evidencia UI. El resultado M08 no suma categorías heterogéneas: Surefire reportó 174 pruebas; la regresión M07 aportó 135 comprobaciones gráficas, M08 integración 31 y CP-21 cinco, para 171 comprobaciones gráficas separadas. M09 añadió 6 comprobaciones focalizadas y repitió tres generadores afectados (27, 30 y 31) como regresiones independientes. CP-19 y CP-23 fueron confirmados manualmente por el estudiante después del hotfix.

## Limitaciones de esta bitácora

- No sustituye la responsabilidad académica del estudiante.
- No afirma lectura directa del Google Docs durante los milestones que no tenían acceso autorizado.
- No incluye prompts íntegros, credenciales, rutas personales ni transcripciones privadas.
- El detalle de resultados está en [el informe M08](auditorias/M08-FINAL-INTEGRATION-REPORT.md) y [su índice de evidencias](evidencias/m08-final/INDEX.md).
