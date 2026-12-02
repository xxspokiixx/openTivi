"""Fake Xtream Codes panel for device testing.

Routes:
  /player_api.php?action=get_live_categories -> JSON categories
  /player_api.php?action=get_live_streams    -> JSON streams
  /live/u/p/<id>.m3u8                        -> local .m3u8 under testdata/live/
  anything else                              -> static from repo root

Run: python testdata/fake_xtream_server.py [port]
"""
import http.server
import json
import os
import time
import urllib.parse

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PORT = int(os.sys.argv[1]) if len(os.sys.argv) > 1 else 8765

CATEGORIES = [{"category_id": "1", "category_name": "Fake Category"}]
STREAMS = [
    {
        "num": 1,
        "name": "Fake Xtream Channel",
        "stream_type": "live",
        "stream_id": 101,
        "stream_icon": "",
        "epg_channel_id": "fx.1",
        "category_id": "1",
        "tv_archive": 1,
        "tv_archive_duration": 7,
    },
    {
        "num": 2,
        "name": "Apple via Xtream",
        "stream_type": "live",
        "stream_id": 102,
        "stream_icon": "",
        "epg_channel_id": "fx.2",
        "category_id": "1",
        "tv_archive": 1,
        "tv_archive_duration": 7,
    },
]


def xmltv_body():
    """Hourly guide from the previous hour up to +5h so the grid has several blocks."""
    def stamp(epoch):
        # localtime + %z keeps wall clock and offset consistent, so the XMLTV
        # timestamps parse back to the intended epochs.
        return time.strftime("%Y%m%d%H%M%S %z", time.localtime(epoch))

    now = time.time()
    hour_start = now - (now % 3600) - 3600  # top of the previous hour
    titles = [
        "Fake News Hour", "Sports Prime", "Movie Marathon",
        "Late Replay", "Morning Show", "Talk of the Town",
    ]
    lines = ['<?xml version="1.0" encoding="UTF-8"?>', "<tv>"]
    for channel_id in ("fx.1", "fx.2"):
        for index in range(6):
            start = hour_start + index * 3600
            lines.append(
                f'  <programme start="{stamp(start)}" stop="{stamp(start + 3600)}" '
                f'channel="{channel_id}">'
            )
            lines.append(f"    <title>{titles[index]}</title>")
            lines.append("  </programme>")
    lines.append("</tv>")
    return "\n".join(lines) + "\n"


class Handler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=ROOT, **kwargs)

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        if parsed.path.endswith("/xmltv.php"):
            self.send_response(200)
            self.send_header("Content-Type", "application/xml")
            self.end_headers()
            self.wfile.write(xmltv_body().encode())
            return
        if parsed.path.endswith("/player_api.php"):
            query = urllib.parse.parse_qs(parsed.query)
            action = query.get("action", [""])[0]
            if action == "get_live_categories":
                body = json.dumps(CATEGORIES)
            elif action == "get_live_streams":
                body = json.dumps(STREAMS)
            elif action == "get_short_epg":
                body = json.dumps({"epg_listings": []})
            else:
                body = json.dumps({"user_info": {"auth": 1}})
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(body.encode())
            return
        if parsed.path.endswith("/timeshift.php"):
            # Catch-up (S2 v0.4): serve the stream's fixture regardless of the window.
            query = urllib.parse.parse_qs(parsed.query)
            stream = query.get("stream", ["101"])[0]
            user = query.get("username", ["u"])[0]
            passwd = query.get("password", ["p"])[0]
            self.path = f"/testdata/live/{user}/{passwd}/{stream}.m3u8"
            super().do_GET()
            return
        if parsed.path.startswith("/live/") or parsed.path.startswith("/streaming/"):
            # HLS fixtures live under testdata/live/, not at repo root; the timeshift
            # (catch-up) route replays the same fixture content for device testing.
            self.path = "/testdata" + parsed.path.replace("/streaming/", "/live/", 1)
        super().do_GET()


if __name__ == "__main__":
    http.server.ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
