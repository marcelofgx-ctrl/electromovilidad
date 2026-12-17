# Electromovilidad 0.1.0 LAB
Proyecto independiente, Java 17, Android SDK 35, minSdk 28. ID uy.electromovilidad.lab. No utiliza Vía Traslados, Cloudflare, Firebase ni cuentas.

## Estado
- Consulta real mediante enlaces externos al mapa público de UTE y a Dónde cargo (servicio independiente de terceros).
- Lista nativa, posición opcional, orden por distancia recta, estados por conector, tiempo mínimo observado, avisos y navegación: implementados en código, requieren fuente JSON autorizada y pruebas Android. No se ha identificado/validado un endpoint UTE con contrato estable. Por defecto la lista nativa está vacía; demostración explícita, sin navegación ni alertas.
- Actualización y alertas únicamente en primer plano, cada 60 segundos. Reinicia observaciones al cerrar el proceso o cambiar fuente; no hay seguimiento 24/7 ni estimación de tiempo restante. Un hueco de más de 150 s reinicia la observación. El contador se refiere a observaciones, no a una hora de inicio oficial. No se afirma continuidad entre consultas.
- El proveedor debe entregar un timestamp de observación real, no la hora de descarga de datos cacheados. No hay ubicación enviada por la app al proveedor; los enlaces externos tienen sus propias políticas.

## Compilar
Con JDK 17, Gradle 8.9 y SDK Android 35 instalado: gradle :app:assembleDebug. APK en app/build/outputs/apk/debug/app-debug.apk. Firma debug solo para pruebas.

## Contrato de adaptación propuesto (NO es una API oficial de UTE)
HTTPS, respuesta 200 JSON; observedAt es Unix epoch en milisegundos para todo el lote, IDs estables por conector. Estados AVAILABLE, CHARGING, OCCUPIED, FAULT, UNKNOWN. Ejemplo ficticio:
```json
{"observedAt": 1797528000000, "connectors":[{"id":"demo-1","station":"Estación ficticia","lat":-34.85,"lon":-56.1,"type":"CCS2","kw":60,"status":"CHARGING"}]}
```
Sustituir el timestamp por la hora real de la observación si se prueba con un servidor de laboratorio. No presentar datos ficticios como reales.

## QA
bash tests/run.sh ejecuta pruebas Java del seguimiento y distancia. Pendiente: compilación Android, instalación y QA 28/32/35/36, verificación del proveedor, pruebas reales de cambio de estado, permisos y navegación.
