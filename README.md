# Electromovilidad 0.3.0 LAB
Aplicación Android independiente, sin enlaces externos en la interfaz. Java 17, SDK 35, minSdk 28.

Pantalla nativa: estaciones agrupadas, dirección, distancia recta desde GPS, filtros de disponibilidad, tarjetas de conectores con potencia y cantidad, indicadores dentro de 10 km (toda la red si no hay ubicación). Actualización automática cada 60 s en primer plano. Ante error de red o datos vencidos, los estados pasan a desconocidos.

Fuente: servicio utilizado por el mapa público de UTE. Validación del 17/12/2026: 220 estaciones. No es un contrato de API pública estable; puede cambiar. No envía ubicación a UTE. La fuente no publica identificadores de conectores individuales ni inicio de sesiones. El contador indica minutos en que se observó la misma cantidad ocupada, no duración exacta de carga ni tiempo restante. Se reinicia ante cambio de cantidad, pérdida de consulta o cierre del proceso. No incluye seguimiento 24/7.

Firma debug de laboratorio, puede requerir desinstalar una versión firmada con otra clave. Pruebas Java: bash tests/run.sh. Pendiente QA visual y conectividad en dispositivo real. No se modifica Vía Traslados.
