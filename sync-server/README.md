# Greatest sync server

Own backend for multi-device sync (blueprint v0.4). One file, no dependencies.

## Run

```bash
python sync-server/greatest_sync_server.py 8090
```

State persists to `sync-server/state.json` (one merged state per token).

## API

- `POST /sync/<token>/merge` — push the device's full local state
  (`{"deviceId", "favorites": [{"url", "updatedAt"}], "positions": [{"url", "positionMs",
  "durationMs", "updatedAt"}]}`); returns the merged state.
- `GET /sync/<token>/state` — pull the merged state.

Favorites merge as a set union (a favorite propagates; a local un-favorite does not beat
another device's favorite). Positions merge last-write-wins by `updatedAt`.

## Notes

- The token is any secret string the user chooses; it scopes one household's data.
- Run behind TLS (reverse proxy) for use over the internet; on a LAN plain HTTP is the
  same trust model as the IPTV panels the apps already talk to.
