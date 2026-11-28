# M09 - Evidencias del hotfix del visualizador

Estas evidencias son nuevas y separadas de la campaña histórica M08. No sustituyen ni se suman a las 171 comprobaciones gráficas históricas.

| Ejecución | Resultado nuevo | Evidencia principal |
|---|---:|---|
| `M09VisualizerHotfixEvidence` | 6/6 PASS | `focused/01-tree-expanded-scroll-bottom-1100x700.png`, `focused/02-tree-zoom-pan-1100x700.png` |
| Regresión `M073TreeEvidence` | 27/27 PASS | `m07.3/verificacion-m07.3.txt` |
| Regresión `M075LaboratoryEvidence` | 30/30 PASS | `m07.5/verificacion-m07.5.txt` |
| Regresión `M08IntegrationEvidence` | 31/31 PASS | `m08-integration/verificacion-m08-integral.txt` |

La evidencia focalizada crea 30, 20 y 10, abre Árbol AVL a 1100x700, ejecuta Verificar balance, selecciona 20, desplaza al final del contenido y prueba el arrastre después de ampliar. Las capturas son `Scene.snapshot` de la aplicación JavaFX real.
