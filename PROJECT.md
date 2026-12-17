# Cheeky Van App — especificación del producto

## Propósito y estado

Instrumentación digital Android, adquisición continua de telemetría, historial y diagnóstico de solo lectura: caja negra del vehículo y tablero visual, optimizados inicialmente para Nessa (Volkswagen Transporter T5.1 2013, 2.0 TDI CAAC, caja manual PAP). La arquitectura deberá admitir perfiles de otros vehículos y adaptadores; un VW gasolina atmosférico es candidato de prueba, sin prometer compatibilidad universal.

Versión comercial 0.1.0. Base funcional integrada mediante PR #13, commit dcbd86a39c1c9be153ebfe9f1842e2bef5677542. PR #14 integra estándares sin cambiar código. La fundación del hito 0 está cerrada. El tablero horizontal, simulación, GPS y nueve PIDs estándar están implementados; no existe todavía caja negra persistente, diagnóstico real ni UDS. B-024 propone conservar la sesión OBD real mediante servicio en primer plano, independiente de la actividad. Ver [arquitectura](docs/architecture.md), [validación](docs/validation.md) y [backlog](docs/BACKLOG.md).

Los requisitos aprobados no constituyen autorización automática de implementación. Las propuestas técnicas pendientes se distinguen en el backlog.

## Engineering Standards

[Engineering Standards adoptado — 1.2.1](https://github.com/tacoviajero/engineering-standards/commit/9e67de499ba8fce98f1625c9e76fa67392223726) (integrado en PR #16; disponibilidad local verificada en R9.2 sobre 581cd2ec240470ea388168779508cee0a0b9c416).

Fuentes obligatorias: [AGENTS](AGENTS.md), este documento, [validación](docs/validation.md), [decisiones](docs/DECISIONS.md) y [backlog](docs/BACKLOG.md).

## Coordinación del trabajo

- Todas las sesiones deben aplicar las [políticas obligatorias](AGENTS.md).
- Plataforma exclusiva: Android nativo.
- Destino de uso: estéreo Android del coche, tipo tablet instalada en el tablero; orientación única horizontal y cinco tabs inferiores. El Xiaomi es un dispositivo provisional de pruebas. Resolución del estéreo pendiente de conocer.
- GESTIÓN Y DESARROLLO: chat «Gestion de cheeky van app», proyecto «Van-Nessa», ChatGPT.
- EJECUCIÓN: chat «Ejecución», proyecto «Cheeky Van App», Codex.
- VERSIONADO: chat «Control de versiones», proyecto «Cheeky Van App», Codex.
- DESPLIEGUE: chat «Despliegue», proyecto «Cheeky Van App», Codex.
- Responsabilidades, autorizaciones y comunicación de cierre: [AGENTS](AGENTS.md).
- Cada entrega identifica la revisión del código y sus verificaciones para coordinar los chats.

## Versionado y formatos

Versión comercial X.Y.Z: X para cambios incompatibles o generacionales, Y para funcionalidades compatibles relevantes, Z para correcciones compatibles. VERSIONADO propone según cambios acumulados y el propietario autoriza. Distinguir versionName, versionCode, commit, etiqueta, APK y firma; versionCode aumenta al preparar una versión comercial autorizada para distribución cuando corresponda. No incrementar por cambios documentales ni commits ordinarios. Identificar origen, destino, hash y evidencia de cada entrega; seguir CONTRIBUTING.md.

Validación visual nativa Android: teléfono horizontal y tablet/estéreo horizontal según uso previsto, referencias nominales adaptadas a dp y viewport efectivo. No se exige escritorio; la orientación vertical histórica del hito 0 no es requisito del tablero actual. Registrar dimensiones reales cuando se conozcan. Aplicar la política responsive enlazada en AGENTS.md sin rediseñar por esta adopción.

## Usuario y escenarios

- Propietario de la camioneta que consulta el estado disponible del vehículo.
- Desarrollo y comprobación del tablero mediante datos simulados.
- Sesiones de lectura mediante un adaptador previamente emparejado.
- El propietario informa que Car Scanner ya se conectó a esta T5 con el adaptador Bluetooth y leyó 201 parámetros. Su listado/exportación será la referencia prioritaria para seleccionar las lecturas reales; se recibió un fragmento CSV y capturas; falta catálogo completo y validación de cada lectura.
- El propietario confirma sensor de temperatura de aceite en el cárter y lectura de ese dato mediante Car Scanner. La disponibilidad en su T5 queda registrada; conectar esa lectura a Cheeky Van App sigue pendiente.

La app es una herramienta complementaria. Los instrumentos y advertencias del
fabricante siguen siendo la referencia para operar el vehículo.

## Requisitos y aceptación

La columna Estado distingue implementación, evidencia ejecutada y pendientes.
Las verificaciones históricas en Xiaomi no certifican la revisión actual ni el estéreo. Consultar docs/validation.md para evidencia por revisión.

| ID | Requisito y etapa | Estado y verificación |
| --- | --- | --- |
| BASE-01 | Hito 0: pantalla inicial oscura, disponibilidad y aviso de seguridad. | Cerrado y aprobado. Lanzamiento y revisión visual en Xiaomi, ambas orientaciones y texto al 200 %, sobre la pantalla histórica. |
| BASE-02 | Hito 0: base sin permisos sensibles; extensiones autorizadas posteriormente. | Base histórica comprobada. Actualmente: Bluetooth emparejado, ubicación COARSE/FINE en primer plano y permiso interno de firma AndroidX; B-024 añade permisos acotados de servicio connectedDevice, notificaciones y wake lock; backup/transferencia excluidos. Tres pruebas actuales de manifiesto y comprobación empaquetada aprobadas. |
| BASE-03 | Compilación y validación reproducibles. | Fundación integrada con CI aprobado. Desarrollo posterior con formato, lint, compilación, APK e instrumentación locales registrados; CI de PR #13 y #14 aprobado. |
| SIM-01 | Fuente de telemetría simulada con procedencia explícita. | Implementada y comprobada con tres pruebas JVM, escenarios y pruebas UI en Xiaomi; cero válido y dato ausente diferenciados. |
| DASH-01 | RPM, velocidad, carga, refrigerante, aceite y admisión/turbo. | Tablero implementado y revisado en Xiaomi. El propietario observó RPM en vivo en la T5. Velocidad, refrigerante y carga quedan pendientes de comprobar. Aceite y datos ampliados tienen presentación simulada o ausencia explícita; integración real pendiente. |
| NAV-01 | Inicio, Tablero, Mapa, Diagnóstico y Ajustes; horizontal y tabs inferiores. | Navegación implementada; lanzamiento horizontal, detalles y retorno comprobados en Xiaomi. Mapa y Diagnóstico son estados vacíos. Ajustes permite escenarios, conexión y ubicación. |
| DASH-02 | Voltaje, acelerador, consumo, correcciones de combustible y combustible restante. | Tarjetas y barras implementadas; datos ampliados simulados o ausentes según escenario. Autonomía y admisión/turbo abren detalles; comprobaciones UI registradas. Cálculos y lecturas reales pendientes. |
| DASH-03 | Hora, temperatura exterior, dos trips, totales, horas de motor; RPM 0–6.000 y velocidad 0–240. | Instrumentos y escalas implementados y revisados en Xiaomi; velocímetro central ampliado y encabezado estable. Hora del Android; temperatura exterior, contadores y marchas son demostración. Rojo RPM 5.000–6.000 según referencia; umbrales térmicos requieren validación del vehículo. Próximo evento solar probado con horario demo; cálculo por fecha/ubicación pendiente. |
| MAP-01 | Mapa, elevación, subidas y bajadas. | Tab con estado vacío. Fuente cartográfica, perfil y cálculo de pendiente pendientes de definición e implementación. |
| DIAG-01 | Catálogo completo de lecturas de ECU, averías y estados. | Tab con estado vacío. Catálogo concreto de los 201 parámetros observados en Car Scanner y lecturas específicas pendientes de integrar. |
| GEO-01 | Coordenadas y altitud reales del Android, independientes de OBD/simulación. | Implementado. Tres pruebas JVM de validez/caducidad aprobadas; permiso preciso, coordenadas y altitud observados en Xiaomi durante simulación. Limpieza al salir y retiro tras 60 s inspeccionados en código; revocación, proveedores y estéreo pendientes de comprobación manual. |
| DATA-01 | Distinguir cero, ausencia, incompatibilidad, malformación y caducidad; aislar fuentes. | Modelos y pruebas JVM de simulación, protocolo y ubicación; UI de sensor ausente y limpieza al desconectar comprobadas con adaptador de prueba. Errores y datos reales requieren hardware. |
| CON-01 | Elegir adaptador ya emparejado y solicitar permiso de conexión. | Primera conexión real en Xiaomi observada por el propietario. Queda comprobar denegación y revocación del permiso. |
| OBD-01 | Descubrir PIDs y leer los nueve parámetros de la [lista OBD](docs/bluetooth.md). | RPM en vivo observadas en la versión anterior. Se añadieron MAP, temperatura de admisión, MAF, presión barométrica y voltaje de ECU. La app publica cada respuesta y prioriza RPM y velocidad. Pendientes el cotejo y la medición del refresco en la T5 con esta versión. |
| OBD-02 | Lista fija de lectura/configuración segura y entrada acotada. | Implementada e inspeccionada; pruebas de parser/allowlist registradas. Respuestas ambiguas de ECU rechazadas. Primera sesión real con RPM observada por el propietario. |
| CON-02 | Cancelación, desconexión, cierre de recursos y adquisición real independiente de la actividad. | B-024: servicio connectedDevice, reconexión y cancelación explícita; CI y aceptación física pendientes. |

## Requisitos nuevos aprobados, aún no implementados

- Mantener pantalla activa mientras la app esté visible, sin impedir bloqueo manual. B-023 integrada y CI aprobado; comprobación física pendiente.
- B-024 implementa conexión y adquisición independientes de la pantalla, pestaña y actividad mientras Android mantiene el proceso. Desconexión explícita o cambio de fuente detienen intentos; la pérdida de enlace borra muestras y recupera la sesión. Validación física pendiente; no se promete continuidad tras force-stop, reinicio del dispositivo o políticas OEM.
- RPM, velocidad y MAP/boost tienen la misma prioridad máxima; medir frecuencia real por parámetro. Boost relativo en bar = (MAP kPa − BARO kPa)/100, sólo con entradas válidas y vigentes.
- Objetivo visual 60 FPS independiente de frecuencia OBD; interpolación exclusivamente visual hacia muestras reales, sin inventar datos ni registrar valores interpolados.
- Caja negra: registrar telemetría real y eventos con tiempo, origen y validez; disponer de historial y evidencia exportable para investigar incidentes. Detalles de implementación y criterios propuestos en backlog.
- Arquitectura extensible por capacidades, sin asumir que todo vehículo admite los mismos PIDs.

## B-003 — registro técnico OBD

Implementación publicada en la rama `feature/b003-obd-technical-log`, pendiente de CI y aceptación. Registro detallado desactivado por defecto, almacenamiento interno JSONL de máximo 8 MiB en cuatro archivos, cola acotada de 512 eventos y exportación explícita mediante selector de documentos Android. Errores de almacenamiento no detienen la adquisición; descarta eventos si se satura la cola. Se omiten identificadores del adaptador, VIN y GPS; el protocolo y las respuestas se restringen a caracteres del marco OBD. No se modifica el scheduler ni se implementa historial de telemetría (B-004/B-007).

## Alcance posterior y exclusiones

El roadmap existente menciona tableros configurables, mapas, viajes,
estimación de combustible e historial diagnóstico para nuestra T5. Sus reglas y criterios detallados
siguen pendientes de definición y aprobación.

Quedan excluidos la entrada arbitraria de comandos, el borrado de códigos DTC y las
escrituras en ECU. La base actual carece de funciones de IA; este documento no
incorpora ninguna al alcance.

## Restricciones y dependencias

- Android 6.0 / API 23 o posterior; Kotlin y Compose/Material 3.
- Un módulo Android con separación progresiva entre presentación, dominio, datos y transporte. Detalle en [arquitectura](docs/architecture.md) y [ADR inicial](docs/decisions/0001-foundation.md).
- Toolchain y dependencias fijadas según [README](README.md) y [procedencia de herramientas](docs/toolchain.md).
- Transporte Bluetooth Classic/RFCOMM y protocolo ELM327/OBD, sujetos a diferencias de firmware y disponibilidad real de sensores.
- La optimización para la T5 se basa en valores y comandos verificados con nuestro vehículo y adaptador; cada lectura específica de Volkswagen requiere comprobar disponibilidad e interpretación.
- Los límites de refresco y consumo deben medirse con hardware antes de comprometer valores de rendimiento.
- Preferencias, historial y diagnóstico locales; exportación explícita por el usuario, protección de identificadores y ubicación. Retención y almacenamiento por definir.

## Decisiones pendientes y cierre de hitos

- Mockups de Inicio y Tablero general aprobados e implementados el 2026-11-17, incluidos los estados de marcha en simulación. La [referencia visual](docs/propuesta-visual.md) define orientación horizontal y tabs inferiores para el estéreo Android. APK final instalado y comprobado en Xiaomi; ver [evidencia](docs/validation.md). Faltan lecturas adicionales reales y comprobación en el estéreo; Mapa y Diagnóstico muestran estados vacíos.
- Fundación cerrada e integrada. Incremento preservado en `5289953` e integrado con las instrucciones globales en `92dc33e`, revisado y aprobado por el propietario; publicación, integración y CI completados mediante PR #13.
- Confirmar el identificador de paquete antes de distribuir una versión firmada.
- La simulación y el tablero horizontal ya tienen comprobaciones en Xiaomi y aceptación del incremento actual por el propietario. Queda revisión en el estéreo definitivo; el documento de [hito 1](docs/milestone-1.md) conserva la planificación de esa primera entrega.
- Con hardware, verificar compatibilidad, permisos, errores y rendimiento con el adaptador. Las respuestas de varias ECU con valores distintos se rechazan como ambiguas; las idénticas se aceptan.
- Obtener el catálogo de Car Scanner de esta T5 (nombres, unidades y valores disponibles); comprobar allí aceite, presión, temperaturas y RPM del turbo antes de profundizar en PIDs específicos. Si falta un dato accesible, informar y avanzar con las demás lecturas.
- Marcha actual y sugerida implementadas visualmente en simulación, incluida reversa y sugerencias condicionales a izquierda/derecha. Detección/estimación real y reglas de recomendación aún requieren definición y validación.

Cada cambio de alcance debe actualizar los requisitos afectados. La estrategia de
pruebas está en [testing](docs/testing.md); las reglas de entrega, en
[CONTRIBUTING.md](CONTRIBUTING.md).
