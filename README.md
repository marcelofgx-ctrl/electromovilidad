# Electromovilidad 0.2.0 LAB
Aplicación Android independiente (Java 17, SDK 35, minSdk 28). No modifica ni usa Vía Traslados.
Consulta nativa del servicio que utiliza el mapa público de UTE: https://movilidad.ute.com.uy/mapa.html. Prueba de conectividad del 17/12/2026 devolvió 220 estaciones. Fuente no documentada como API pública estable; puede cambiar o limitarse. Sin credenciales personales ni envío de ubicación al servicio de estaciones.
- Estados agrupados por estación, tipo, potencia y cantidad, con coordenadas y dirección. Distancia recta calculada localmente, actualización cada 60 s en primer plano.
- No hay identificadores individuales ni timestamps de comienzo de carga. El contador muestra minutos con igual cantidad ocupada observada en consultas consecutivas; no identifica una sesión, no garantiza continuidad entre consultas, y se reinicia ante huecos de más de 150 segundos, cambios de cantidad o cierre de proceso. La hora de consulta no es la hora de actualización del proveedor.
- No se estima tiempo restante; avisos por liberación individual desactivados en esta versión al faltar identidad estable. Navegación externa opcional.
- Firma debug LAB; una instalación anterior con certificado diferente debe desinstalarse antes de instalar esta APK. No es una versión de producción.
- Pruebas Java: bash tests/run.sh. Compilación: gradle :app:assembleDebug (JDK 17, Gradle 8.9, SDK 35). Pendiente QA físico Android y pruebas de cambios reales de ocupación.
