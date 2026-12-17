"""
EV charging simulator for the KUKSA Databroker (kuksa.val.v2). It plays the car:
- every second it publishes the charging signals (battery, power, range, ...);
- it owns the charging actuators, so Start/Stop and the charge limit sent by the app arrive here;
- before each step it reads back battery level, charging state, cable and limit from the broker,
  so values set from the KUKSA CLI ("publish ...") are taken over instead of overwritten.

Run (from tools/kuksa-sim, with the Databroker already running):
    .venv\\Scripts\\python charging_provider.py --soc 40 --limit 80 [--autostart]

While it runs, type "unplug" (charging stops by itself -> "Charging interrupted" in the app)
or "plug" and press Enter. Ctrl+C stops the simulator.
"""

import argparse
import queue
import threading
import time

import grpc
from kuksa.val.v2 import types_pb2 as types
from kuksa.val.v2 import val_pb2 as val
from kuksa.val.v2 import val_pb2_grpc as val_grpc

BATTERY = "Vehicle.Powertrain.TractionBattery"
CHARGING = f"{BATTERY}.Charging"
START_STOP = f"{CHARGING}.StartStopCharging"
CHARGE_LIMIT = f"{CHARGING}.ChargeLimit"
TIMER_MODE = f"{CHARGING}.Timer.Mode"
TIMER_TIME = f"{CHARGING}.Timer.Time"
ACTUATORS = [START_STOP, CHARGE_LIMIT, TIMER_MODE, TIMER_TIME]
SOC = f"{BATTERY}.StateOfCharge.Current"
IS_CHARGING = f"{CHARGING}.IsCharging"
CABLE = f"{CHARGING}.ChargingPort.AnyPosition.IsChargingCableConnected"
READ_BACK = [SOC, IS_CHARGING, CABLE, CHARGE_LIMIT]   # what the CLI may change

CAPACITY_KWH = 75
POWER_KW = 11.0
KM_PER_PERCENT = 4.5
SIM_SECONDS_PER_TICK = 60   # one real second = one minute of charging


def same(a, b):
    """Compares two v2 Values; floats with a small tolerance (the broker stores them as float32)."""
    if a.WhichOneof("typed_value") == "float" and b.WhichOneof("typed_value") == "float":
        return abs(a.float - b.float) < 0.05
    return a == b


class Car:
    def __init__(self, soc, limit, charging):
        self.soc, self.limit, self.charging, self.cable = soc, limit, charging, True
        self.lock = threading.Lock()
        self.last_published = {}   # what we published last time, to spot changes made by others

    def start(self):
        if not self.cable:
            print("[car] cannot start: cable not connected")
        elif self.soc >= self.limit:
            print("[car] cannot start: already at the charge limit")
        else:
            self.charging = True

    def tick(self):
        if not self.charging:
            return
        if self.soc < self.limit:
            self.soc = min(self.soc + POWER_KW * SIM_SECONDS_PER_TICK / 3600 / CAPACITY_KWH * 100, self.limit)
        if self.soc >= self.limit:
            self.charging = False
            print(f"[car] limit {self.limit}% reached, charging completed")

    def signals(self):
        """What the car publishes, as VSS path -> v2 Value."""
        power_w = POWER_KW * 1000 if self.charging else 0
        seconds_left = (self.limit - self.soc) / 100 * CAPACITY_KWH / POWER_KW * 3600 if self.charging else 0
        return {
            SOC: types.Value(float=round(self.soc, 1)),
            f"{BATTERY}.StateOfCharge.CurrentEnergy": types.Value(float=self.soc / 100 * CAPACITY_KWH),
            f"{BATTERY}.NetCapacity": types.Value(uint32=CAPACITY_KWH),
            f"{BATTERY}.CurrentPower": types.Value(float=power_w),
            f"{BATTERY}.Range": types.Value(uint32=int(self.soc * KM_PER_PERCENT * 1000)),
            IS_CHARGING: types.Value(bool=self.charging),
            f"{CHARGING}.TimeToComplete": types.Value(uint32=int(seconds_left)),
            CABLE: types.Value(bool=self.cable),
            START_STOP: types.Value(string="START" if self.charging else "STOP"),
            CHARGE_LIMIT: types.Value(uint32=self.limit),
        }

    def take_over(self, published):
        """Adopts values someone else published since our last step (e.g. from the CLI)."""
        for path, value in published.items():
            mine = self.last_published.get(path)
            if mine is None or same(value, mine):
                continue
            new = getattr(value, value.WhichOneof("typed_value"))
            print(f"[cli] {path.split('.')[-1]} = {new}")
            if path == SOC:
                self.soc = float(new)
            elif path == IS_CHARGING:
                self.charging = bool(new)
            elif path == CABLE:
                self.cable = bool(new)
            elif path == CHARGE_LIMIT:
                self.limit = int(new)

    def status(self):
        state = "CHARGING" if self.charging else "idle"
        print(f"[car] SOC {self.soc:5.1f}%  limit {self.limit}%  {state}  cable {'on' if self.cable else 'off'}")


def listen_for_actuations(stub, car):
    """Claims the actuators; the broker then forwards every app command here."""
    requests = queue.Queue()
    requests.put(val.OpenProviderStreamRequest(provide_actuation_request=val.ProvideActuationRequest(
        actuator_identifiers=[types.SignalID(path=p) for p in ACTUATORS])))

    def keep_open():
        # The stream must stay open: when this generator ends, the broker drops the provider.
        while True:
            yield requests.get()

    # The broker names signals by numeric id in these requests.
    paths = {m.id: m.path for p in ACTUATORS for m in stub.ListMetadata(val.ListMetadataRequest(root=p)).metadata}

    for response in stub.OpenProviderStream(keep_open()):
        if response.HasField("provide_actuation_response"):
            print("[provider] ready: app commands will arrive here")
        for request in response.batch_actuate_stream_request.actuate_requests:
            path = request.signal_id.path or paths.get(request.signal_id.id, "?")
            value = getattr(request.value, request.value.WhichOneof("typed_value"))
            print(f"[app] {path.split('.')[-1]} = {value}")
            with car.lock:
                if path == START_STOP and value == "START":
                    car.start()
                elif path == START_STOP and value == "STOP":
                    car.charging = False
                elif path == CHARGE_LIMIT:
                    car.limit = int(value)
                    car.charging = car.charging and car.soc < car.limit
                # Timer.Mode / Timer.Time: received and printed; the scheduled start is not simulated.


def read_keyboard(car):
    while True:
        cmd = input().strip().lower()
        with car.lock:
            if cmd == "unplug":
                car.cable, car.charging = False, False
            elif cmd == "plug":
                car.cable = True
            else:
                print('type "unplug" or "plug"')
                continue
            car.status()


def main():
    parser = argparse.ArgumentParser(description="EV charging simulator for KUKSA Databroker")
    parser.add_argument("--soc", type=float, default=40.0, help="starting battery level, percent")
    parser.add_argument("--limit", type=int, default=80, help="starting charge limit, percent")
    parser.add_argument("--autostart", action="store_true", help="start charging right away")
    args = parser.parse_args()

    channel = grpc.insecure_channel("127.0.0.1:55555")
    try:
        grpc.channel_ready_future(channel).result(timeout=5)
    except grpc.FutureTimeoutError:
        print("Databroker not reachable on port 55555. Start it first, then run this again.")
        return
    stub = val_grpc.VALStub(channel)
    car = Car(args.soc, args.limit, args.autostart)

    threading.Thread(target=listen_for_actuations, args=(stub, car), daemon=True).start()
    threading.Thread(target=read_keyboard, args=(car,), daemon=True).start()
    print('connected; type "unplug" or "plug" and press Enter, Ctrl+C to stop')

    try:
        seconds = 0
        while True:
            response = stub.GetValues(val.GetValuesRequest(signal_ids=[types.SignalID(path=p) for p in READ_BACK]))
            published = {p: dp.value for p, dp in zip(READ_BACK, response.data_points) if dp.HasField("value")}
            with car.lock:
                car.take_over(published)
                car.tick()
                values = car.signals()
                car.last_published = values
            for path, value in values.items():
                stub.PublishValue(val.PublishValueRequest(
                    signal_id=types.SignalID(path=path), data_point=types.Datapoint(value=value)))
            if seconds % 5 == 0:
                car.status()
            seconds += 1
            time.sleep(1)
    except grpc.RpcError as e:
        print(f"Lost the Databroker ({e.code().name}). Restart it, then run this again.")
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
