# Registro de decisiones

Los ADR técnicos existentes conservan su autoridad: [fundación](decisions/0001-foundation.md), [política target SDK y lint](decisions/0002-target-sdk-lint-policy.md).

| ID | Fecha | Estado | Decisión y motivo | Referencia |
| --- | --- | --- | --- | --- |
| D-001 | 2026-12-16 | Aprobada e integrada | Adoptar Engineering Standards 1.2.0 y cuatro roles; sustituye coordinación anterior de tres chats. Centralizar decisiones y comunicación para evitar duplicación. | [Estándar](https://github.com/tacoviajero/engineering-standards/commit/30c902980acafe178b9a7c9c4e676b477cf23a9a) |
| D-002 | 2026-12-16 | Aprobada e integrada | Preservar incremento local mediante PR #13 y merge commit, sin renumerar 0.1.0 ni desplegar. | [PR #13](https://github.com/tacoviajero/cheeky-van-app/pull/13) |

| D-003 | Fecha original no registrada | Aprobada | Caja negra y conexión persistente hasta desconexión explícita; pantalla activa mientras visible. Sustituye sesión ligada a actividad como objetivo, no como estado implementado. | PROJECT.md; B-007, B-023, B-024 |
| D-004 | Fecha original no registrada | Aprobada | RPM, velocidad y boost con prioridad máxima; boost relativo derivado de MAP/BARO válidos. | B-005, B-006 |
| D-005 | Fecha original no registrada | Aprobada | Objetivo 60 FPS visual, separado de adquisición real. | B-012 |
| D-006 | Fecha original no registrada | Aprobada | Extender arquitectura por capacidades a otros VW y adaptadores, conservando Nessa como referencia. Sustituye exclusión absoluta multivehículo. | B-011 |
| D-007 | 2026-12-16 | Restricción vigente | Sólo lectura y configuración segura; no DTC clear, comandos arbitrarios ni escrituras ECU. | AGENTS.md |
| D-008 | 2026-12-16 | Propuesta | Foreground service, Room, scheduler independiente, logs separados y UDS por catálogo verificado. Requiere aprobación de diseño/implementación; no confundir con decisiones de producto. | architecture.md; BACKLOG.md |

| D-009 | 2026-12-16 | Adoptada y verificada localmente (R9.2) | Adoptar 1.2.1: restricción textual obligatoria en todos los handoffs operativos, sin alterar controles técnicos. | [Estándar](https://github.com/tacoviajero/engineering-standards/commit/9e67de499ba8fce98f1625c9e76fa67392223726) |

| D-010 | 2026-12-16 | Aprobada; implementación en revisión | B-024: servicio connectedDevice, propietario único de la sesión en proceso, desconexión desde app/notificación, reintento acotado y wake lock renovable durante sesión real. Sin reinicio automático del proceso ni almacenamiento. | [ADR 0003](decisions/0003-persistent-obd.md) |

| D-011 | 2026-12-18 | Aprobada; adopción documental propuesta para integración | Adoptar Engineering Standards 1.3.0 en Cheeky Van App, sustituyendo la asignación de implementación GitHub a GESTIÓN: diseño y handoffs en GESTIÓN; implementación y validación local en EJECUCIÓN; commits/integración/publicación en VERSIONADO; DESPLIEGUE sin cambios. Aplicar restricciones de herramientas y ejecución programática, sin alterar código, versión ni la validación física obligatoria del vehículo. | [Publicación canónica](https://github.com/tacoviajero/engineering-standards/commit/76cf6be3a34686ee7ddd66e9fa9cbd36245ee36d); AGENTS.md; PROJECT.md |

Fechas originales desconocidas se conservan como tales. Las decisiones nuevas de producto se registran por instrucción del propietario durante la reconciliación; no constituyen evidencia de ejecución.
