# AVL Market - M10: entrega final y release v1.0.0

**Veredicto:** GO, condicionado a la publicación de este commit y de la etiqueta anotada `v1.0.0`.

## Validación de entrega

| Comprobación | Resultado real |
|---|---|
| PDF académico principal | 28 páginas; portada, resultados y cierre revisados visualmente. |
| Anexo IA Codex/Claude | 131 páginas; portada, contenido intermedio y cierre revisados visualmente. |
| Copia extraída del paquete | `mvnw.cmd clean test`: 174 pruebas, 0 fallos, 0 errores, 0 omitidas. |
| Arranque desde copia extraída | `mvnw.cmd javafx:run` llegó al objetivo JavaFX y permaneció ejecutándose durante 12 segundos sin error de recursos. |
| Privacidad del paquete | Sin `.git`, `target`, JSONL, credenciales, tokens, configuraciones IDE ni rutas personales innecesarias. |

## Artefacto entregable

El ZIP definitivo se crea fuera del repositorio. Incluye código fuente reproducible, ambos PDF, evidencias académicas organizadas y copias depuradas de bitácora IA. No incluye JSONL originales ni conversaciones ajenas.

## Evidencia y límites

- 24/24 casos académicos aprobados con modalidades de evidencia diferenciadas.
- No se suman Surefire, comprobaciones gráficas, laboratorio y aceptación humana como una sola suite.
- La transcripción íntegra de ChatGPT M00-M05 no fue recuperada; la limitación está declarada en el informe y anexo.
- La validación de JavaFX se ejecutó en Windows; no se afirma compatibilidad multiplataforma probada.
