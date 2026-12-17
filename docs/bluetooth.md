# Primera conexión Bluetooth

El botón Bluetooth solicita CONNECT en Android 12+ y lista dispositivos Classic ya
emparejados. No realiza descubrimiento. Probar adaptador usa un transporte ELM simulado
con el mismo coordinador y parser; su indicador PRUEBA identifica los datos ficticios.

La sesión RFCOMM/SPP usa ATZ, ATE0, ATL0, ATS0, ATH0, ATSP0 y ATDPN. El
descubrimiento empieza con 0100 y sigue con 0120 y 0140 cuando la ECU anuncia
el siguiente rango. Solo se consultan lecturas compatibles de esta lista fija:

| Lectura | Consulta | Unidad |
| --- | --- | --- |
| RPM | 010C | rpm |
| Velocidad | 010D | km/h |
| Refrigerante | 0105 | °C |
| Carga calculada | 0104 | % |
| Presión absoluta de admisión (MAP) | 010B | kPa |
| Temperatura de admisión | 010F | °C |
| Caudal de aire (MAF) | 0110 | g/s |
| Presión barométrica | 0133 | kPa |
| Voltaje en la ECU | 0142 | V |

El socket conecta con límite de 12 segundos; cada respuesta tiene 8 segundos y un
máximo de 4096 bytes ASCII. Los datos malformados se distinguen de NO DATA y cero.
Las respuestas idénticas de varias ECU se aceptan; las contradictorias se rechazan.

Desconectar o cambiar de fuente limpia las lecturas y cierra la sesión. B-024 conserva
la sesión real al salir o bloquear la actividad mientras Android mantiene el servicio.
La pérdida limpia datos y reintenta con demora de 2 a 30 s; el permiso revocado exige
una acción del usuario. La notificación permite desconectar. Simular pérdida permite
comprobar el fallo sin vehículo, sin servicio ni reintento automático. La app publica cada respuesta al
recibirla y consulta RPM y velocidad en cada ronda. Alterna una lectura secundaria
por ronda y mantiene una pausa de 100 ms antes de la siguiente. Las consultas son
secuenciales. La latencia del adaptador y la ECU determinan la frecuencia real.

El propietario observó la conexión y RPM en vivo en la versión anterior. Queda
medir la frecuencia de esta versión en la T5 y cotejar los PIDs nuevos con Car
Scanner. Aceite, presión solicitada y RPM del turbo quedan pendientes de
identificar y validar sus consultas.

Referencias: [permisos Android](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions),
[RFCOMM](https://developer.android.com/develop/connectivity/bluetooth/connect-bluetooth-devices),
[ELM327](https://www.elmelectronics.com/wp-content/uploads/2016/07/ELM327DS.pdf).
