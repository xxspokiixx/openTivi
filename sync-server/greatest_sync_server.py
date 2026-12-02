"""Greatest multi-device sync server (v0.4, S1).

Single-file backend with no dependencies: stores one merged state per token and
resolves conflicts last-write-wins by `updatedAt` (positions) and set union
(favorites). Clients push their full local state and receive the merged state.

Run:
    python sync-server/greatest_sync_server.py [port]

State is persisted to sync-server/state.json after every change.

API (token is any secret string the user chooses):
    POST /sync/<token>/merge   body: {"deviceId": str,
                                      "favorites":   [{"url": str, "updatedAt": ms}],
                                      "positions":   [{"url": str, "positionMs": ms,
                                                       "durationMs": ms, "updatedAt": ms}]}
                               returns the merged state {"favorites": [...],
                               "positions": [...], "serverTime": ms}
    GET  /sync/<token>/state   returns the stored merged state (or empty).
"""
import json
import os
import sys
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROOT = os.path.dirname(os.path.abspath(__file__))
STATE_PATH = os.path.join(ROOT, "state.json")

LOCK = threading.Lock()


def load_state():
    if not os.path.exists(STATE_PATH):
        return {"favorites": [], "positions": []}
    with open(STATE_PATH, "r", encoding="utf-8") as handle:
        return json.load(handle)


def save_state(state):
    tmp = STATE_PATH + ".tmp"
    with open(tmp, "w", encoding="utf-8") as handle:
        json.dump(state, handle)
    os.replace(tmp, STATE_PATH)


def merge_item_maps(current_map, incoming_items, key):
    """Last-write-wins by updatedAt; items without a newer timestamp keep the stored one."""
    for item in incoming_items:
        identity = item.get(key)
        if not identity:
            continue
        incoming_updated = item.get("updatedAt", 0)
        stored = current_map.get(identity)
        if stored is None or incoming_updated >= stored.get("updatedAt", 0):
            current_map[identity] = item
    return current_map


def merge_state(stored, incoming):
    favorites = merge_item_maps(
        {item["url"]: item for item in stored.get("favorites", [])},
        incoming.get("favorites", []),
        "url",
    )
    positions = merge_item_maps(
        {item["url"]: item for item in stored.get("positions", [])},
        incoming.get("positions", []),
        "url",
    )
    return {
        "favorites": sorted(favorites.values(), key=lambda item: item["url"]),
        "positions": sorted(positions.values(), key=lambda item: item["url"]),
    }


class Handler(BaseHTTPRequestHandler):
    def _send_json(self, code, body):
        payload = json.dumps(body).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def do_POST(self):
        parts = self.path.strip("/").split("/")
        # /sync/<token>/merge
        if len(parts) == 3 and parts[0] == "sync" and parts[2] == "merge":
            token = parts[1]
            try:
                length = int(self.headers.get("Content-Length", "0"))
                incoming = json.loads(self.rfile.read(length) or b"{}")
            except (ValueError, json.JSONDecodeError):
                self._send_json(400, {"error": "invalid json"})
                return
            with LOCK:
                stored = load_state()
                merged = merge_state(stored.get(token, {"favorites": [], "positions": []}), incoming)
                stored[token] = merged
                merged["serverTime"] = int(time.time() * 1000)
                save_state(stored)
            self._send_json(200, merged)
            return
        self._send_json(404, {"error": "not found"})

    def do_GET(self):
        parts = self.path.strip("/").split("/")
        if len(parts) == 3 and parts[0] == "sync" and parts[2] == "state":
            with LOCK:
                stored = load_state()
                state = stored.get(parts[1], {"favorites": [], "positions": []})
            state["serverTime"] = int(time.time() * 1000)
            self._send_json(200, state)
            return
        self._send_json(404, {"error": "not found"})

    def log_message(self, fmt, *args):
        sys.stderr.write("%s - %s\n" % (self.address_string(), fmt % args))


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8090
    server = ThreadingHTTPServer(("0.0.0.0", port), Handler)
    print(f"Greatest sync server on 0.0.0.0:{port} (state: {STATE_PATH})")
    server.serve_forever()
