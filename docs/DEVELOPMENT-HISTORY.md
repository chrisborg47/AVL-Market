# AVL Market - Historial cronológico de desarrollo

Repositorio: [chrisborg47/AVL-Market](https://github.com/chrisborg47/AVL-Market). Los enlaces de commit llevan a evidencia pública; M00-M05 preceden al primer commit y por ello no tienen hash inventado.

| Milestone | Agente principal | Objetivo y trabajo | Hallazgo/corrección | Pruebas o evidencia | Commit público |
|---|---|---|---|---|---|
| M00 | ChatGPT GPT-6.2 + estudiante | Analizar enunciado y alcance. | AVL propio, GUI y bitácora IA obligatorios. | Enunciado y requisitos. | Pre-Git |
| M01 | ChatGPT GPT-6.2 + estudiante | Entrevista y levantamiento inicial. | Se aclararon actores, almacenamiento temporal y reglas. | Bitácora académica previa. | Pre-Git |
| M02 | ChatGPT GPT-6.2 + estudiante | Refinar decisiones y validarlas. | Código inmutable, CRC y sin persistencia. | Documento académico. | Pre-Git |
| M03 | ChatGPT GPT-6.2 + estudiante | Requisitos, reglas y trazabilidad. | RF/RNF/RN/CA definidos. | Documento académico. | Pre-Git |
| M04 | ChatGPT GPT-6.2 + estudiante | UML y casos de uso. | Ocho CU y matriz de pruebas. | Documento académico. | Pre-Git |
| M05 | ChatGPT GPT-6.2 + estudiante | Mockups y recursos. | Opción 2 se fijó como referencia canónica. | Paquete de assets y mockups. | Pre-Git |
| M06.0 | Codex Terra 5.6 | Auditoría inicial de repo, PDF, ZIP y entorno. | PATH Java inconsistente; Maven ausente; Google Docs pendiente. | Informe M06.0. | Pre-Git |
| M06.1 | Codex Terra 5.6 | Maven Wrapper, modelo `Product` y validaciones. | `BigDecimal`, código inmutable y validaciones independientes de JavaFX. | 13 pruebas. | [ad9c883](https://github.com/chrisborg47/AVL-Market/commit/ad9c883694d1c61357116d988e7cf8a9055c1434) |
| M06.2 | Codex Terra 5.6 | Núcleo AVL propio y pruebas estructurales iniciales. | Nodo encapsulado, snapshots y verificación integral. | 27 pruebas. | [ad9c883](https://github.com/chrisborg47/AVL-Market/commit/ad9c883694d1c61357116d988e7cf8a9055c1434) |
| M06.3 | Claude Code Opus 5.5 | Auditoría del núcleo, ampliación de pruebas y corrección de validaciones. | Oráculos independientes, pruebas aleatorias y casos límite de validación. | 88 pruebas. | [ad9c883](https://github.com/chrisborg47/AVL-Market/commit/ad9c883694d1c61357116d988e7cf8a9055c1434) |
| M07.1-M07.2 | Claude Code Opus 5.5 | AppShell JavaFX, assets, servicio e inventario CRUD. | Sidebar único y operaciones sobre el AVL comercial. | 125 pruebas y evidencias M07. | [8a55235](https://github.com/chrisborg47/AVL-Market/commit/8a55235371521c8af657f535c03368bdd96d1e54) |
| M07.3-M07.4 | Claude Code Opus 5.5 | Visualizador/recorridos/verificación; Dashboard y estadísticas. | Representación desde snapshots, ocho EST reales. | 148 pruebas. | [7ee37dd](https://github.com/chrisborg47/AVL-Market/commit/7ee37dd254b1b28dc9832ffdef7eaca660a417d0) |
| M07.5 | Claude Code Opus 5.5 | Laboratorio aislado con doce escenarios. | Árboles de prueba independientes del inventario. | 174 pruebas; 288 comprobaciones internas. | [0cc5788](https://github.com/chrisborg47/AVL-Market/commit/0cc5788eb149cb0fdd456fe37f7d53eaf0ee6188) |
| M08 UI | Claude Code Opus 5.5; consolidado por Codex | Correcciones responsive verificadas. | Cuatro defectos a 1100×700 corregidos. | X01/X02 y regresión final. | [eaad1e2](https://github.com/chrisborg47/AVL-Market/commit/eaad1e2dcd84f82be83363f413e3f6dd848c879c) |
| M08 pruebas | Claude Code Opus 5.5; consolidado por Codex | Evidencia integral, CP-21 y regresión gráfica. | CP-21 se comprobó con dos JVM independientes. | 31 + 5 comprobaciones M08. | [81a9ed3](https://github.com/chrisborg47/AVL-Market/commit/81a9ed3bb619350d73e5a372cf2f960c7d8ef0b3) |
| M08 docs | Claude Code Opus 5.5; consolidado por Codex | Informe final, 29 capturas, resumen y README. | Separación entre pruebas Surefire y comprobaciones gráficas. | Informe e índice M08. | [f82c53f](https://github.com/chrisborg47/AVL-Market/commit/f82c53f1fccf0b08dbfeac2899cc8f6594ca837d) |

## Tabla de trazabilidad para el documento académico

| Área | Resultado verificable | Evidencia pública/local | Estado |
|---|---|---|---|
| AVL | LL/RR/LR/RL: raíz 20, altura 2, 1/1/2/2 rotaciones | Informe M08 y E16-E19 | Aprobado técnico |
| Carga masiva | 1.000 nodos, altura 10, 990 rotaciones | E22 y pruebas AVL | Aprobado técnico |
| CRUD y validación | Registro, duplicado, búsqueda, actualización, eliminación y rechazo de inválidos | E03-E11 | Aprobado técnico |
| Visualizador y recorridos | Snapshot real, conexiones, nodos y tres recorridos | E12-E14 | CP-19: aceptación manual pendiente |
| Estadísticas | EST-01 a EST-08 calculadas desde datos reales | E02 y E15 | Aprobado técnico |
| Laboratorio | 12 escenarios, 288 comprobaciones | E16-E23 | Aprobado técnico |
| Temporalidad | Segundo proceso JVM inicia vacío | E24/E24a/E24b | Aprobado técnico |
| Arquitectura | 11 reglas automáticas | CP-24 y pruebas de arquitectura | Aprobado técnico |
| Ejecución manual | Aplicación abre y se revisa por el estudiante | Instrucciones README | CP-23 pendiente |

## Evidencias y limitaciones

- [Informe M08](auditorias/M08-FINAL-INTEGRATION-REPORT.md)
- [Índice de 29 capturas](evidencias/m08-final/INDEX.md)
- [Registro de contribuciones IA](AI-DEVELOPMENT-TRACE.md)

Limitaciones conservadas: inventario solo en memoria; dibujo aproximado de 71.000 px para 1.000 nodos; escenarios fijos del laboratorio; tiempos dependientes del equipo; nombres largos truncados en columnas a 1100×700; CP-19 y CP-23 pendientes de aceptación humana.
