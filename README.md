# EV Charge Manager (AAOS POC)

An Android Automotive OS app for monitoring and controlling the charging of an electric vehicle.
It is built with Kotlin and Jetpack Compose. Live vehicle data comes from the
**Eclipse KUKSA Databroker** through the `kuksa.val.v2` gRPC API, using standard
**VSS 6.0** signals.

## Features

- Live charging status: battery level, charging power, time remaining, estimated range and charge limit.
- Charging session card: start time, duration, energy added and average power.
- Start and stop charging, with a confirmation dialog before stopping.
- Charge limit setting, sent to the vehicle.
- Scheduled charging: a start time and the days of the week.
- Dialogs for *Charging completed* (limit reached) and *Charging interrupted* (charging stopped
  by the vehicle or charger, for example when the cable is unplugged).
- Connection badge (*Vehicle connected* / *Vehicle disconnected*), with automatic reconnection
  when the connection to the Databroker drops.
  
## Demo

A short walkthrough of the app with the KUKSA Databroker and the vehicle simulator:
[docs/demo.mp4](docs/Video Project.mp4)

## Architecture

The app is split into layers. The UI never knows where its data comes from.

```
ui      Compose screens, dialogs, ChargingViewModel
  │
domain  models (ChargeSession, ChargeSchedule, ChargingStatus),
  │     use cases, VehicleEnergyRepository interface
  │
data    fake/    FakeVehicleEnergyRepository       in-app simulator
        kuksa/   KuksaVehicleEnergyRepository      KUKSA Databroker implementation
                 KuksaDataBroker                   the only gRPC code (subscribe, actuate, reconnect)
                 VssSignals, ChargingReading       VSS paths and raw values
        mapper/  ChargingMapper                    VSS units (W, m, s) to app units (kW, km, min)
        cache/   ChargeSessionTracker              session values the vehicle does not send,
                                                   and COMPLETED / STOPPED / INTERRUPTED detection
app     EvChargeApplication, MainActivity,
        di/AppContainer                            manual dependency injection
```

How the parts connect when the app uses KUKSA:

```
tools/kuksa-sim (Python provider, acts as the car)
        │  publishes sensors, owns actuators
        ▼
KUKSA Databroker (Docker, port 55555)
        │  gRPC kuksa.val.v2: subscribe / actuate
        ▼
EV Charge Manager (AAOS emulator, reaches the laptop at 10.0.2.2)
```

### VSS signals used

| App value | VSS signal | Type |
| --- | --- | --- |
| Battery level | `Vehicle.Powertrain.TractionBattery.StateOfCharge.Current` | sensor, % |
| Energy in battery | `…TractionBattery.StateOfCharge.CurrentEnergy` | sensor, kWh |
| Charging power | `…TractionBattery.CurrentPower` | sensor, W |
| Estimated range | `…TractionBattery.Range` | sensor, m |
| Is charging | `…TractionBattery.Charging.IsCharging` | sensor |
| Time remaining | `…TractionBattery.Charging.TimeToComplete` | sensor, s |
| Cable connected | `…Charging.ChargingPort.AnyPosition.IsChargingCableConnected` | sensor |
| Charge limit | `…TractionBattery.Charging.ChargeLimit` | actuator, % |
| Start / stop | `…TractionBattery.Charging.StartStopCharging` | actuator, START / STOP |
| Scheduled start | `…TractionBattery.Charging.Timer.Mode`, `Timer.Time` | actuators |

## Running the app

### Requirements

- Android Studio and an **Android Automotive OS** emulator.
- Docker Desktop, for the KUKSA Databroker.
- Python 3.11 or newer, for the vehicle simulator.

### 1. Start the KUKSA Databroker

```powershell
docker run -it --rm --name kuksa-databroker -p 55555:55555 ghcr.io/eclipse-kuksa/kuksa-databroker:latest --insecure
```

Keep this window open. The `--insecure` flag disables TLS and authorization, which is fine for a
local POC only.

### 2. Start the vehicle simulator

First time only:

```powershell
cd tools\kuksa-sim
python -m venv .venv
.venv\Scripts\python -m pip install kuksa-client
```

Then start it:

```powershell
.venv\Scripts\python charging_provider.py --soc 40 --autostart
```

Options: `--soc` sets the starting battery level, `--limit` the starting charge limit, and
`--autostart` starts charging right away. One real second is one minute of charging.

While it runs, type `unplug` and press Enter to disconnect the cable: if the car was charging, charging
stops by itself and the app shows *Charging interrupted*. Type `plug` to reconnect it. Start, stop and
the charge limit come from the app. Press Ctrl+C to stop the simulator.

The simulator also takes over values published from the KUKSA CLI while it runs, for example
`publish Vehicle.Powertrain.TractionBattery.StateOfCharge.Current 85` or `...Charging.IsCharging false`
(charging stops by itself, so the app shows *Charging interrupted*).

To send a command the way the app does, without the app, use
`.venv\Scripts\python actuate.py limit 90`, or `start`, `stop`, `timer`.

### 3. Run the app

Open the project in Android Studio and run it on the AAOS emulator.
From the emulator the app connects to the Databroker at `10.0.2.2:55555`.

### Switching the data source

In `app/src/main/java/.../app/di/AppContainer.kt`:

```kotlin
private val dataSource = VehicleDataSource.KUKSA      // Databroker + tools/kuksa-sim
private val dataSource = VehicleDataSource.SIMULATOR  // in-app simulator, nothing else needed
```

With `SIMULATOR`, a long press on the screen triggers a demo interruption.

## Known limitations and next steps

- **Scheduled charging:** VSS has a single start time (`Timer.Time`), with no days of the week.
  The app sends the next matching start, so charging starts once rather than every week, and the
  schedule is kept in memory only.
- **Before the first data arrives**, the screen shows default values. The *Vehicle disconnected*
  badge makes this visible.
- **Security:** plaintext gRPC with no token. A real vehicle setup needs TLS and authorization.
- **Session duration** is real time, while the simulator charges faster than real time
  (one minute per second), so energy added and duration do not match in demos.
- **The simulator** receives the scheduled start (`Timer.Mode`, `Timer.Time`) but does not start
  charging at that time, and it must be restarted if the Databroker restarts.
- **Tests:** there are no automated tests yet. `ChargingMapper` and `ChargeSessionTracker` are the first candidates.
- **Platform integration:** the app talks to KUKSA directly. In a production AAOS setup, KUKSA would
  feed the VHAL and the app would read through the Car API. Because of the layered architecture,
  that only needs another `VehicleEnergyRepository` implementation.
