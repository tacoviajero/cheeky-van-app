# ADR 0003 — Persistent OBD connection (B-024)

Status: approved for implementation, pending CI and physical acceptance.

The real OBD session must survive activity visibility and recreation. One
application-scoped controller serializes attempts using the existing connection
mutex; only a user-started non-exported connectedDevice foreground service can
activate a live session. Bluetooth permission remains required; notification
permission is optional on API 33+. A notification opens the dashboard or ends
the session. Simulation does not require a foreground service or wake lock.
Location remains activity-scoped.

A partial wake lock with ten-minute leases renewed every five minutes is held
only during a requested live service; it prevents CPU suspension, not screen
sleep, and increases battery use. Disconnect, source change, permission failure
and service destruction release it. No boot receiver, automatic process restart
or stored adapter identifier is introduced. Android/OEM process killing, force-stop,
radio loss and unpowered adapters remain external limits. After process death a
new user action is required.

Retry transient failures with delays from 2 to 30 seconds, fresh ELM
initialization and cleared readings. Permission failure requires user action.
A complete secondary rotation (at least three rounds) of exclusively NO DATA
is treated as ECU unavailable; isolated unavailable readings are not. The
existing allowlist, scheduler and parser remain unchanged. Switching source is
an intentional disconnect, not concurrent simulation and live monitoring.

References:
- [Android connectedDevice foreground service](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [Foreground service start restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
- [User stopping foreground services](https://developer.android.com/develop/background-work/services/fgs/handle-user-stopping)
