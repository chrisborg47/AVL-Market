# AVL Market - Informe M09 de cierre académico

**Veredicto M09.0:** auditoría técnica y aceptación manual CP-19/CP-23 completadas; **M09 permanece abierto** únicamente por el documento académico final y la preparación privada de la bitácora auténtica.

## Línea base comprobada

- `main` y `origin/main`: `d1120fea67003c1a05119aa99d6ca35beef0430c`.
- Versión candidata: `v0.9.0-rc`.
- Hotfix M09 local: `d3d1c7b28e552d25869b0affe69a9b4b4aae2b29`; conserva la versión candidata y corrige únicamente la navegación del visualizador.
- Cinco etiquetas disponibles: v0.1.0-core a v0.9.0-rc.
- Documentos M08, historial, bitácora retrospectiva y 29 capturas: presentes.
- El enunciado PDF fue revisado nuevamente: exige AVL propio, GUI, requisitos/UML, pruebas documentadas y bitácora de interacción IA.
- No se repitió M08 completo porque el código permanece intacto desde la verificación de 174/174 y no hay evidencia de regresión.

## Matriz de cumplimiento

| Requisito oficial | Implementación | Evidencia | Estado | Observación |
|---|---|---|---|---|
| AVL propio y operaciones | `AvlTree`, rotaciones, eliminación, recorridos, verificación | Pruebas de estructura, M08, E16-E22 | CUMPLE TÉCNICAMENTE | Sin `TreeMap`/`TreeSet` como sustitutos. |
| GUI de inventario y CRUD | JavaFX, `InventoryService`, vistas y diálogos | E03-E11, 174 Surefire, aceptación M09 | CUMPLE | CP-23 confirmado manualmente por el estudiante. |
| Clave, validaciones y CRC | `Product`, `ProductValidator`, `BigDecimal` | E05, E06, pruebas de validación | CUMPLE TÉCNICAMENTE | Código positivo, único e inmutable. |
| Rotaciones y eliminación | LL/RR/LR/RL, sucesor inorden y rebalanceo | E16-E21, laboratorio | CUMPLE TÉCNICAMENTE | Resultados calculados y comprobados. |
| Carga de 1.000 | AVL y laboratorio | E22, pruebas bulk | CUMPLE TÉCNICAMENTE | Altura 10, 990 rotaciones. |
| Visualización AVL | Snapshot, conexiones, inspector, recorridos y hotfix | E12-E14, M09 6/6, aceptación M09 | CUMPLE | CP-19 confirmado manualmente por el estudiante. |
| Estadísticas reales | EST-01 a EST-08 | E02, E15, pruebas de servicio | CUMPLE TÉCNICAMENTE | Valores provenientes del inventario real. |
| Laboratorio aislado | Doce escenarios sobre árboles independientes | E16-E23, 288 comprobaciones | CUMPLE TÉCNICAMENTE | No altera inventario comercial. |
| Requisitos, UML y casos de uso | Documento académico administrado por ChatGPT | M08 informa correspondencia; no se releyó Google Docs en esta sesión | PENDIENTE DOCUMENTAL | ChatGPT debe confirmar su versión final. |
| Bitácora auténtica de IA | Dos JSONL originales privados y copias académicas depuradas | Directorio privado `AVL-Market-Private-Academic-Logs` y ZIP privado | PENDIENTE DOCUMENTAL | Se recuperaron M06.0–M09; ChatGPT M00–M05 no fue recuperado en esta operación. No publicar originales. |
| Instrucciones de ejecución | README y Maven Wrapper | README, E00, aceptación M09 | CUMPLE | CP-23 confirmado manualmente por el estudiante. |

## Casos de prueba CP-01 a CP-24

| Estado | Casos |
|---|---|
| CUMPLE TÉCNICAMENTE | CP-01 a CP-18, CP-20 a CP-22 y CP-24 |
| APROBADOS MANUALMENTE | CP-19 (visualizador y usabilidad), CP-23 (ejecución y usabilidad) |

La matriz detallada y sus referencias se mantiene en el informe M08, sección 9. La confirmación del estudiante es general y no se descompone en observaciones individuales no proporcionadas.

## Conversaciones auténticas

Se recuperaron copias literales privadas de una sesión Codex asociada a AVL Market y de una sesión Claude Code asociada a la misma ruta. No se recuperó en esta sesión una exportación independiente de ChatGPT para M00-M05; corresponde a ChatGPT según el plan del proyecto. Los originales contienen metadatos privados y no se incluyen en Git, GitHub ni este informe.

## Limitaciones y condiciones de release

- CP-19 y CP-23 necesitan confirmación explícita del estudiante usando la guía M09.
- La bitácora auténtica debe seleccionarse y redactarse de manera controlada antes de una entrega académica compartible.
- El PDF final del documento académico lo proporcionará ChatGPT.
- No crear `v1.0.0`, release de GitHub ni ZIP definitivo hasta que se cumplan estas condiciones y el estudiante lo autorice.
