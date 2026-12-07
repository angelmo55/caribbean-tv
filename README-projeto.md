# Caribbean 1.1.0 - edicion offline
Esta version usa ID y codigo de 6 caracteres. No requiere servicios de activacion online ni cobra renovaciones automaticamente.
- Plano completo: 90 dias desde la activacion. Renovar un plan activo suma 90 dias.
- Teste gratis: 5 horas desde la activacion; una vez por instalacion.
- Bloqueio manual: solo funciona al introducir el codigo en el aparato del cliente. No hay corte remoto.
- Avisos: una vez por dia en la app durante los ultimos 7 dias. Notificaciones de fondo sujetas a permisos y restricciones Android.
- Activaciones anteriores validas migran una sola vez a 90 dias en la primera apertura de 1.1.0.
- El ID rota tras cada activacion: pide el ID actual para renovar. No se reutilizan codigos consumidos.
Actualiza ambos APK sin desinstalar ni borrar datos. El Ativador conserva el PIN y los registros; su PIN inicial no cambia.
No distribuyas el Ativador, su PIN, los ZIP ni sus claves a los clientes. Comparte solo el APK cliente.

## Limites
La verificacion offline de 6 caracteres usa una clave compartida que puede extraerse de las APK.
Tiene menos proteccion que las firmas largas. No es una plataforma comercial antifraude.
El bloqueo depende del reloj y almacenamiento locales, con deteccion basica de retrocesos.
Reinstalar, borrar datos o modificar la APK puede eludir restricciones. No existe revocacion remota.
Caribbean TV no controla VLC ni garantiza vencimiento en receptores externos si su proceso termina.
No hay confirmacion automatica de Pix ni de que un codigo emitido haya sido activado.

## Compilacion
Proyecto Android Studio completo: Gradle y wrapper incluidos, SDK 35, minSdk 23.
Usa ./gradlew assembleDebug o scripts/build.sh con Android SDK, Java, ECJ/R8 y dependencias apropiadas.
scripts/test.sh valida las regresiones del cliente. scripts/test-license.sh valida las licencias con un arnes de preferencias locales.
El Ativador no requiere permiso INTERNET.
Las claves de firma de desarrollo se mantienen para actualizar instalaciones existentes. No las reemplaces.
No cambies offline-code.bin unilateralmente: debe coincidir en cliente y Ativador y conservarse en futuras actualizaciones.

## TMDB
La clave personal TMDB se incluye solo en el APK cliente entregado, nunca en estos ZIP.
Para compilar tu propia copia, suministra LUMA_TMDB_KEY_FILE a scripts/build.sh, o configura tu clave en la variante local.
Consulta Guia-Caribbean-1.1.0.pdf para el uso. No hay un dispositivo Android real disponible para verificar la interfaz de esta compilacion.
