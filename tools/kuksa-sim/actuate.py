"""
Sends one actuation request through kuksa.val.v2, the same way the app will.

Examples (from tools/kuksa-sim):
    .venv\\Scripts\\python actuate.py limit 90
    .venv\\Scripts\\python actuate.py start
    .venv\\Scripts\\python actuate.py stop
    .venv\\Scripts\\python actuate.py timer START_TIME 2026-12-10T08:30:00Z
"""

import argparse
import sys

import grpc
from kuksa.val.v2 import types_pb2 as types
from kuksa.val.v2 import val_pb2 as val
from kuksa.val.v2 import val_pb2_grpc as val_grpc

CHARGING = "Vehicle.Powertrain.TractionBattery.Charging"


def actuate(stub, path, value):
    stub.Actuate(val.ActuateRequest(signal_id=types.SignalID(path=path), value=value))
    print(f"OK  {path} -> {value}".strip())


def main():
    parser = argparse.ArgumentParser(description="Send a v2 actuation to KUKSA Databroker")
    parser.add_argument("command", choices=["start", "stop", "limit", "timer"])
    parser.add_argument("args", nargs="*")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=55555)
    a = parser.parse_args()

    stub = val_grpc.VALStub(grpc.insecure_channel(f"{a.host}:{a.port}"))
    try:
        if a.command in ("start", "stop"):
            actuate(stub, f"{CHARGING}.StartStopCharging", types.Value(string=a.command.upper()))
        elif a.command == "limit":
            actuate(stub, f"{CHARGING}.ChargeLimit", types.Value(uint32=int(a.args[0])))
        elif a.command == "timer":
            actuate(stub, f"{CHARGING}.Timer.Mode", types.Value(string=a.args[0].upper()))
            if len(a.args) > 1:
                actuate(stub, f"{CHARGING}.Timer.Time", types.Value(string=a.args[1]))
    except IndexError:
        parser.error("missing value, see the examples at the top of the file")
    except grpc.RpcError as e:
        # UNAVAILABLE here usually means the simulator (provider) is not running.
        print(f"FAILED  {e.code().name}: {e.details()}")
        sys.exit(1)


if __name__ == "__main__":
    main()
