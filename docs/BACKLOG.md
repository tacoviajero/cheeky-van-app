# Backlog

Registrar una tarea no autoriza implementarla. Prioridades propuestas P0 (base y diagnóstico), P1 (ampliación), P2 (futuro). Requisito aprobado no autoriza implementación.

| ID | Estado | Alcance |
| --- | --- | --- |
| R1–R5 | Cerrado | Preservación, validación, publicación, revisión e integración de PR #13; CI posterior aprobado. |
| R6 | Cerrado remoto | PR #14 integrada; CI posterior aprobado. |
| R7 | Cerrado remoto | Reconciliar estado funcional, arquitectura, evidencia y alcance con main y decisiones del propietario. |
| R8 | Cerrado remoto | Consolidar decisiones y backlog funcional priorizado, contrastando con código vigente. |
| R9 | Cerrado | Reconciliar workspace local sin sobrescribir trabajo ni reescribir historial. |
| V-001 | Pendiente | Validación física de nueve PIDs, frecuencia, permisos, pérdida/reconexión y estéreo definitivo. |
| V-002 | Pendiente | Cobertura aislada de corte tras 0120, bloque extendido malformado y publicación temporal secundaria. |

## Desarrollo funcional

| ID | Prioridad | Estado | Alcance / aceptación |
| --- | --- | --- | --- |
| B-001 | P0 | Cerrado | Reconciliación Git verificada en R9.1/R9.2. |
| B-002 | P0 | Cerrado | Estándares 1.2.1 integrados y verificados localmente en R9.2. |
| B-003 | P0 | Implementado en rama; CI y aceptación pendientes | Log técnico independiente: eventos TX/RX, latencia, protocolo, sensores, errores, reconexión, frecuencia, cola persistente, rotación, ajustes y exportación JSONL. |
| B-004 | P0 | Propuesta | Timestamp por muestra, reloj monotónico, unidad, PID, origen, validez, vehículo/sesión; métricas y pérdidas. |
| B-005 | P0 | Requisito aprobado | Scheduler secuencial independiente por vencimiento; RPM/velocidad/MAP misma prioridad máxima. Objetivo exploratorio 5–10 Hz por señal, medir hardware; no garantía. No bloquear por PID incompatible. |
| B-006 | P0 | Requisito aprobado | Boost relativo (MAP−BARO)/100 bar; BARO vigente, sin valor inventado. MAP ya existe; prioridad y cálculo pendientes. |
| B-007 | P0 | Requisito aprobado; diseño pendiente | Sesiones persistentes automáticas al conectar, sobreviven cierre UI y pérdida de enlace; escritura asíncrona, recuperación y errores visibles. Room candidato. |
| B-008 | P0 | Propuesta | Marcador manual de incidente (luz resorte, MIL, pérdida potencia, turbo, ruido, otro); uso detenido o pasajero. |
| B-009 | P0 | Propuesta | DTC almacenados/pendientes/permanentes y freeze frame en lectura, con fecha y disponibilidad; no interferir con señales rápidas. |
| B-010 | P0 | Propuesta | Exportar CSV/JSON de muestras originales y log técnico separado; privacidad y exportación explícita. |
| B-011 | P0 | Requisito aprobado | Perfiles por capacidades; Nessa y VW gasolina candidato; separar transporte, protocolo y modelo de vehículo. |
| B-012 | P1 | Requisito aprobado | Objetivo 60 FPS Inicio/Tablero; medir estéreo, interpolar sólo presentación, detener al caducar/desconectar; números/log reales. |
| B-013 | P1 | Propuesta | Catálogo estándar ampliado: aceite, acelerador, EGR, rail, consumo, EGT, etc.; validar disponibilidad y unidades. Nueve PIDs ya implementados. |
| B-014 | P1 | Propuesta | Historial sincronizado y gráficas con huecos explícitos. |
| B-015 | P1 | Propuesta | Eventos conexión, motor, ralentí, parada/reanudación, errores y disponibilidad; distinguir inferencias. |
| B-016 | P1 | Propuesta | Ventana incidente 120 s antes/después si disponibles, referencia sesión completa. |
| B-017 | P1 | Propuesta | GPS opcional, altitud, pendiente estimada y contexto; GPS actual existe, historial pendiente. |
| B-018 | P1 | Propuesta | Anomalías contextuales; no diagnosticar turbo por MAP aislado ni fijar umbrales sin evidencia. |
| B-019 | P0 | Investigación propuesta | Identificar presión solicitada/real VAG, referencias y unidades; no inventar DIDs. |
| B-020 | P2 | Propuesta | Lecturas avanzadas turbo/EGR/DPF y estados de limitación. |
| B-021 | P2 | Investigación propuesta | Comparar adaptadores con log y latencia real; sin compra autorizada. |
| B-022 | P2 | Investigación futura | CAN pasivo/híbrido, gateway y seguridad; no instalar ni transmitir sin diseño autorizado. |
| B-023 | P0 | Integrado; validación física pendiente | Pantalla activa visible, bloqueo manual permitido; prueba timeout 15 s y sesión 30 min. |
| B-024 | P0 | Implementación en revisión | Servicio connectedDevice, notificación, wake lock acotado y desconexión explícita; reintentos 2–30 s, sin muestras antiguas. CI y aceptación física pendientes; force-stop no garantizado. |
| B-025 | P0 | Investigación propuesta | Identificar ECU real, HW/SW/protocolo; Bosch exacto no confirmado. |
| B-026 | P0 | Propuesta | Catálogo por perfil: identificador, servicio, unidad, escala, evidencia, disponibilidad y frecuencia. |
| B-027 | P0 | Investigación propuesta | Compatibilidad ISO-TP/UDS del adaptador; sólo consultas verificadas. |
| B-028 | P1 | Propuesta | UDS lectura allowlisted, DIDs verificados; no escrituras ni comandos arbitrarios. |
| B-029 | P1 | Investigación propuesta | Agrupación/lectura periódica UDS sólo si soportada y segura. |
| B-030 | P1 | Propuesta | Turbo solicitado/real, actuador y N75 si verificados; comparar misma referencia. |
| B-031 | P1 | Propuesta | DPF diferencial, regeneración, hollín/ceniza y EGT si verificados. |
| B-032 | P2 | Propuesta | Rail solicitado/real e inyectores, correcciones verificadas. |
| B-033 | P2 | Propuesta | Otros módulos y protocolos, alcance separado. |
| B-034 | P1 | Pendiente decisión | Retirar simulación de UI o conservar modo demo; mantener fixtures de pruebas. |
| B-035 | P2 | Planificación existente | Mapa, viajes, consumo, marcha real, tableros configurables; criterios pendientes. |

Orden propuesto: R9; B-023/024; B-003/004/007; B-005/006; B-008/009/010; B-012 y ampliaciones. Investigación ECU en paralelo sin interferir con adquisición. Riesgo 3 para persistencia, concurrencia y adquisición compartida. Aprobar diseño y criterios antes de implementar.
