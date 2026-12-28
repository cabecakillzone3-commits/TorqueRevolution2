# Torque Evolution 0.3.0-alpha

## Implemented in this source revision
- Starts live OBD polling automatically after a successful Bluetooth Classic SPP or Wi-Fi TCP connection.
- Discovers supported Mode 01 PID ranges using 0100, 0120, 0140, 0160 and 0180 bitmaps.
- Polls a preferred set of standard live-data PIDs only when advertised by the ECU; falls back to a conservative common-PID set when bitmap discovery is unavailable.
- Adds Mode 01 PID 01 readiness/MIL/DTC-count reporting.
- Adds decoders for calculated engine load, intake manifold pressure, ignition timing, MAF, run time, fuel level, ambient temperature and oil temperature.
- Keeps ELM request/response traffic serialized through the connection transport.
- Increments Android version to 0.3.0-alpha / versionCode 4.

## Validation performed
- `javac` compilation of the platform-independent OBD and J1939 parser classes.
- Parser smoke tests: RPM, speed, DTC, supported PID bitmap, readiness response and J1939 frame parsing.

## Not yet validated
- Full Android Gradle build and installation on a device.
- Live connection against a physical ELM327 adapter and vehicle.
- Vehicle-specific enhanced PIDs, manufacturer-specific ECU diagnostics, bidirectional controls, coding, ABS/airbag/body modules, and complete J1939 support.
- Readiness monitor names are not inferred from raw bitmap bytes in this revision; raw bytes are shown to avoid presenting guessed monitor states as facts.

This is an independent clean-room Android implementation. It does not contain or redistribute Torque Pro proprietary source code.
