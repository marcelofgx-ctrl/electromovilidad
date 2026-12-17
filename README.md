# Electromovilidad 0.5.0 LAB

Android independiente (Java 17, SDK 35, minSdk 28). No se modifica Vía Traslados.

- Paneles nativos con gradientes, grano fino, relieve, iconografía vectorial de vehículo y estación; estados esmeralda, rubí, ámbar y gris; relojes de duración.
- Catálogo del mapa público de UTE, búsqueda y distancia desde GPS local. El catálogo **no se interpreta como estado en vivo**.
- Detalle de estación con contrato JSON que incluye cantidades y marcas temporales agrupadas por tipo y potencia. Validación de frescura (120 segundos), fuente, aviso, identidad cuando se dispone de ID y coherencia de cantidades. Duraciones al instante de la muestra, no tiempo restante. No se asignan IDs físicos ficticios.
- Consulta de detalle por HTTPS a un proveedor de solo lectura previamente autorizado y configurado por el usuario. No se incluyen credenciales de terceros. El acceso anónimo directo al servicio de detalle investigado respondió HTTP 401; no existe una fuente de detalle habilitada por defecto.
- Vista de diseño explícitamente histórica, separada de la pantalla operativa: muestra el registro de Barradas del 17/12/2026 a las 18:30:34, nunca como disponibilidad actual.
- Pendientes: acceso de reutilización autorizado, pruebas en dispositivo real y mapa cartográfico interactivo.

La APK es una candidata LAB, no una versión operativa de disponibilidad. Firma debug. Ejecutar pruebas con `bash tests/run.sh`.
