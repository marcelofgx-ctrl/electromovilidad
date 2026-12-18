# Electromovilidad 0.6.0 LAB — integración en preparación

Android independiente. Basada en 0.5.0; no toca Vía Traslados ni la distribución existente.

- Inventario persistente en dispositivo, separado del estado real. Barradas conserva las coordenadas verificadas (-34.8763551, -56.0377477).
- Catálogo oficial de UTE por defecto. Opcionalmente, un catálogo de proveedor autorizado que entregue `estaciones[]` con `id,n,dir,lat,lng,con[]`; conector `t,kw,n`. Los IDs de estación se usan en la URL de detalle configurada. Si falla el catálogo autorizado ya guardado, se conserva su identificación en vez de sustituirla por un identificador ajeno.
- Detalle por HTTPS (contrato 1 de solo lectura) con ID y verificación de frescura, aviso y edad; respuesta de otra estación, anterior, futura, sin edad válida o inconsistente no puede activar los indicadores. Los tiempos se calculan al momento de la lectura, no se prolongan a partir de datos viejos. El estado ocupado indica conexión, no necesariamente energía transferida.
- Consulta independiente del catálogo, recuperación de errores, búsqueda persistente y ajustes de insets Android 35.
- No se incorporan credenciales ajenas, automatizaciones de navegador, datos simulados como actuales ni redirecciones a otras webs.

## Evidencia del 17/12/2026
El sitio público Dónde Cargo indicó estado global libre de Plaza Paul Harris a las 22:24, pero el panel de conectores informó que su última lectura era de 3,9 h atrás: «UTE no contestó en 3 s». El detalle anónimo directo ya había devuelto HTTP 401. El mapa oficial de UTE cargó la cartografía sin marcadores al consultar desde el navegador. Por eso no se certifica la integración en vivo.
 
**Gate de publicación:** no publicar una APK como operativa hasta confirmar un acceso de integración apropiado, varias lecturas nuevas de Barradas con disponibilidad y tiempos, y probar en el dispositivo. El parámetro de catálogo permite incorporar todos los IDs cuando el proveedor confirme la interfaz.
