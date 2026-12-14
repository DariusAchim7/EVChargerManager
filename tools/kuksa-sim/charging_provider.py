"""
EV charging simulator for the KUKSA Databroker (kuksa.val.v2).

Acts as the "car": it publishes charging signals (state of charge, power,
time to complete, range...) and owns the charging actuators, so start/stop,
charge limit and timer requests sent by the app arrive here and are applied.

Run (from tools/kuksa-sim):
    .venv\\Scripts\\python charging_provider.py
    .venv\\Scripts\\python charging_provider.py --soc 40 --speed 60 --autostart

While it runs, type a command and press Enter:
    start | stop | unplug | plug | soc <0-100> | limit <0-100> | status | quit
"""

import argparse
import queue
import threading
import time
from dataclasses import dataclass
from datetime import datetime, timezone

import grpc
from kuksa.val.v2 import types_pb2 as types
from kuksa.val.v2 import val_pb2 as val
from kuksa.val.v2 import val_pb2_grpc as val_grpc

BATTERY = "Vehicle.Powertrain.TractionBattery"
CHARGING = f"{BATTERY}.Charging"

# Sensors this script publishes.
SOC = f"{BATTERY}.StateOfCharge.Current"                 # float, percent
SOC_ENERGY = f"{BATTERY}.StateOfCharge.CurrentEnergy"    # float, kWh
NET_CAPACITY = f"{BATTERY}.NetCapacity"                  # uint16, kWh
CURRENT_POWER = f"{BATTERY}.CurrentPower"                # float, W (positive = into the battery)
RANGE = f"{BATTERY}.Range"                               # uint32, m
IS_CHARGING = f"{CHARGING}.IsCharging"                   # bool
TIME_TO_COMPLETE = f"{CHARGING}.TimeToComplete"          # uint32, s
CABLE_CONNECTED = f"{CHARGING}.ChargingPort.AnyPosition.IsChargingCableConnected"  # bool

# Actuators this script owns. The app writes their target value, we apply it.
START_STOP = f"{CHARGING}.StartStopCharging"             # string: START / STOP
CHARGE_LIMIT = f"{CHARGING}.ChargeLimit"                 # uint8, percent
TIMER_MODE = f"{CHARGING}.Timer.Mode"                    # string: INACTIVE / START_TIME / END_TIME
TIMER_TIME = f"{CHARGING}.Timer.Time"                    # string, ISO 8601

ACTUATORS = [START_STOP, CHARGE_LIMIT, TIMER_MODE, TIMER_TIME]

CAPACITY_KWH = 75          # battery size
MAX_POWER_KW = 11.0        # AC wallbox
KM_PER_PERCENT = 4.5       # about 450 km on a full battery


def value_of(python_value, kind):
    """Wraps a Python value in a v2 Value of the given VSS kind."""
    if kind == "float":
        return types.Value(float=float(python_value))
    if kind == "bool":
        return types.Value(bool=bool(python_value))
    if kind == "uint32":       # also used for uint8 / uint16 signals
        return types.Value(uint32=int(python_value))
    if kind == "string":
        return types.Value(string=str(python_value))
    raise ValueError(kind)


def python_value(value):
    """Reads whatever field is set in a v2 Value."""
    field = value.WhichOneof("typed_value")
    return getattr(value, field) if field else None


@dataclass
class CarState:
    soc: float = 40.0
    limit: int = 80
    charging: bool = False
    cable: bool = True
    timer_mode: str = "INACTIVE"
    timer_time: str = ""

    def power_kw(self) -> float:
        if not self.charging:
            return 0.0
        # Real cars slow down near full; taper linearly above 80 %.
        if self.soc <= 80:
            return MAX_POWER_KW
        return max(1.5, MAX_POWER_KW * (100 - self.soc) / 20)

    def seconds_to_limit(self) -> int:
        if not self.charging or self.soc >= self.limit:
            return 0
        power = self.power_kw()
        missing_kwh = (self.limit - self.soc) / 100 * CAPACITY_KWH
        return int(missing_kwh / power * 3600) if power > 0 else 0


class ChargingSimulator:
    def __init__(self, host: str, port: int, speed: float, state: CarState):
        self.target = f"{host}:{port}"
        self.speed = speed
        self.state = state
        self.lock = threading.Lock()
        self.running = True
        self.stub = None

    # ---------- connection ----------

    def connect(self):
        channel = grpc.insecure_channel(self.target)
        grpc.channel_ready_future(channel).result(timeout=5)
        self.stub = val_grpc.VALStub(channel)

    def publish(self, path, value):
        self.stub.PublishValue(
            val.PublishValueRequest(
                signal_id=types.SignalID(path=path),
                data_point=types.Datapoint(value=value),
            )
        )

    def publish_all(self):
        with self.lock:
            s = self.state
            values = {
                SOC: value_of(round(s.soc, 1), "float"),
                SOC_ENERGY: value_of(round(s.soc / 100 * CAPACITY_KWH, 2), "float"),
                NET_CAPACITY: value_of(CAPACITY_KWH, "uint32"),
                CURRENT_POWER: value_of(round(s.power_kw() * 1000), "float"),
                RANGE: value_of(int(s.soc * KM_PER_PERCENT * 1000), "uint32"),
                IS_CHARGING: value_of(s.charging, "bool"),
                TIME_TO_COMPLETE: value_of(s.seconds_to_limit(), "uint32"),
                CABLE_CONNECTED: value_of(s.cable, "bool"),
                # Current value of the actuators, so the app sees what is applied.
                START_STOP: value_of("START" if s.charging else "STOP", "string"),
                CHARGE_LIMIT: value_of(s.limit, "uint32"),
                TIMER_MODE: value_of(s.timer_mode, "string"),
            }
            if s.timer_time:
                values[TIMER_TIME] = value_of(s.timer_time, "string")
        for path, value in values.items():
            self.publish(path, value)

    # ---------- actuation requests from the app ----------

    def provider_stream(self):
        """Claims the actuators and applies every request the broker forwards."""
        requests = queue.Queue()
        requests.put(
            val.OpenProviderStreamRequest(
                provide_actuation_request=val.ProvideActuationRequest(
                    actuator_identifiers=[types.SignalID(path=p) for p in ACTUATORS]
                )
            )
        )

        def outgoing():
            # Keeps the stream open: when this generator ends, the broker drops the provider.
            while self.running:
                try:
                    yield requests.get(timeout=1)
                except queue.Empty:
                    continue

        for response in self.stub.OpenProviderStream(outgoing()):
            if response.HasField("provide_actuation_response"):
                print("[provider] actuators claimed:", ", ".join(p.split(".")[-1] for p in ACTUATORS))
            elif response.HasField("batch_actuate_stream_request"):
                for request in response.batch_actuate_stream_request.actuate_requests:
                    path = request.signal_id.path or self.stub_path(request.signal_id.id)
                    self.apply_actuation(path, python_value(request.value))
                    requests.put(
                        val.OpenProviderStreamRequest(
                            batch_actuate_stream_response=val.BatchActuateStreamResponse(
                                signal_id=request.signal_id,
                                error=types.Error(code=types.ERROR_CODE_OK),
                            )
                        )
                    )
                self.publish_all()

    def stub_path(self, signal_id):
        # The broker sends numeric ids; look the path up once.
        if not hasattr(self, "_paths"):
            self._paths = {}
            for path in ACTUATORS:
                meta = self.stub.ListMetadata(val.ListMetadataRequest(root=path)).metadata
                for m in meta:
                    self._paths[m.id] = m.path
        return self._paths.get(signal_id, str(signal_id))

    def apply_actuation(self, path, value):
        print(f"[app] {path.split('.')[-1]} = {value}")
        with self.lock:
            s = self.state
            if path == START_STOP:
                if value == "START":
                    self.try_start()
                elif value == "STOP":
                    s.charging = False
            elif path == CHARGE_LIMIT:
                s.limit = max(0, min(100, int(value)))
                if s.charging and s.soc >= s.limit:
                    s.charging = False
            elif path == TIMER_MODE:
                s.timer_mode = str(value)
            elif path == TIMER_TIME:
                s.timer_time = str(value)

    def try_start(self):
        """Call with the lock held."""
        s = self.state
        if not s.cable:
            print("[car] cannot start: cable not connected")
        elif s.soc >= s.limit:
            print("[car] cannot start: already at the charge limit")
        else:
            s.charging = True

    # ---------- simulation ----------

    def tick(self, dt_seconds: float):
        with self.lock:
            s = self.state
            self.check_timer()
            if s.charging:
                added_kwh = s.power_kw() * (dt_seconds * self.speed) / 3600
                s.soc = min(100.0, s.soc + added_kwh / CAPACITY_KWH * 100)
                if s.soc >= s.limit:
                    s.soc = float(s.limit)
                    s.charging = False
                    print(f"[car] charge limit {s.limit}% reached, charging completed")

    def check_timer(self):
        """START_TIME mode: start charging once the chosen time has passed. Lock held."""
        s = self.state
        if s.timer_mode != "START_TIME" or not s.timer_time or s.charging:
            return
        try:
            start = datetime.fromisoformat(s.timer_time.replace("Z", "+00:00"))
        except ValueError:
            return
        if start.tzinfo is None:
            start = start.replace(tzinfo=timezone.utc)
        if datetime.now(timezone.utc) >= start:
            print("[car] scheduled start time reached")
            s.timer_mode = "INACTIVE"
            self.try_start()

    # ---------- keyboard ----------

    def keyboard(self):
        while self.running:
            try:
                parts = input().strip().lower().split()
            except EOFError:
                return
            if not parts:
                continue
            cmd, arg = parts[0], (parts[1] if len(parts) > 1 else None)
            with self.lock:
                s = self.state
                if cmd == "start":
                    self.try_start()
                elif cmd == "stop":
                    s.charging = False
                elif cmd == "unplug":
                    # Charging stops without anyone asking: the app should show "interrupted".
                    s.cable = False
                    s.charging = False
                elif cmd == "plug":
                    s.cable = True
                elif cmd == "soc" and arg:
                    s.soc = max(0.0, min(100.0, float(arg)))
                elif cmd == "limit" and arg:
                    s.limit = max(0, min(100, int(arg)))
                elif cmd == "status":
                    pass
                elif cmd in ("quit", "exit", "q"):
                    self.running = False
                    return
                else:
                    print("commands: start | stop | unplug | plug | soc N | limit N | status | quit")
                    continue
            self.print_status()

    def print_status(self):
        with self.lock:
            s = self.state
            print(
                f"[car] SOC {s.soc:5.1f}%  limit {s.limit}%  "
                f"{'CHARGING' if s.charging else 'idle    '}  {s.power_kw():4.1f} kW  "
                f"cable {'on' if s.cable else 'off'}  timer {s.timer_mode} {s.timer_time}"
            )

    # ---------- main loop ----------

    def run(self):
        threading.Thread(target=self.keyboard, daemon=True).start()
        threading.Thread(target=self.provider_stream_safe, daemon=True).start()
        while self.running:
            try:
                self.connect()
                print(f"[provider] connected to {self.target}")
                last = time.monotonic()
                shown = 0.0
                while self.running:
                    now = time.monotonic()
                    self.tick(now - last)
                    last = now
                    self.publish_all()
                    if now - shown >= 5:
                        self.print_status()
                        shown = now
                    time.sleep(1)
            except (grpc.RpcError, grpc.FutureTimeoutError) as e:
                print(f"[provider] broker not reachable at {self.target} ({type(e).__name__}), retrying in 3 s")
                time.sleep(3)

    def provider_stream_safe(self):
        # Runs for the whole program and re-claims the actuators after the broker restarts.
        while self.running:
            if self.stub is None:
                time.sleep(1)
                continue
            try:
                self.provider_stream()
            except grpc.RpcError as e:
                if self.running:
                    print(f"[provider] actuator stream closed: {e.code().name}, retrying in 3 s")
            time.sleep(3)


def main():
    parser = argparse.ArgumentParser(description="EV charging simulator for KUKSA Databroker")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=55555)
    parser.add_argument("--soc", type=float, default=40.0, help="starting state of charge, percent")
    parser.add_argument("--limit", type=int, default=80, help="starting charge limit, percent")
    parser.add_argument("--speed", type=float, default=60.0,
                        help="simulated seconds per real second (60 = one minute of charging per second)")
    parser.add_argument("--autostart", action="store_true", help="start charging right away")
    args = parser.parse_args()

    state = CarState(soc=args.soc, limit=args.limit, charging=args.autostart)
    print(__doc__.split("While it runs,")[1].strip())
    try:
        ChargingSimulator(args.host, args.port, args.speed, state).run()
    except KeyboardInterrupt:
        pass
    print("bye")


if __name__ == "__main__":
    main()
