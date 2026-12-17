# Electromovilidad 0.1.0 LAB
Aplicación Android independiente, Java 17, SDK 35, minSdk 28. ID `uy.electromovilidad.lab`. Sin dependencias de Vía Traslados.

Consulta pública mediante enlaces a UTE y Dónde Cargo. La lista nativa y el contador de ocupación requieren un proveedor JSON autorizado; no se dispone aún de una API UTE validada. Datos de demostración explícitamente ficticios. Seguimiento únicamente en primer plano. Firma debug solo para LAB.

Compilar con `gradle :app:assembleDebug` (Gradle 8.9, SDK 35). Pruebas: `bash tests/run.sh`.
