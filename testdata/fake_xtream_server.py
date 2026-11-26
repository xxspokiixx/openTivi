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
    },
    {
        "num": 2,
        "name": "Apple via Xtream",
        "stream_type": "live",
        "stream_id": 102,
        "stream_icon": "",
        "epg_channel_id": "",
        "category_id": "1",
    },
]


class Handler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=ROOT, **kwargs)

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        if parsed.path.endswith("/player_api.php"):
            query = urllib.parse.parse_qs(parsed.query)
            action = query.get("action", [""])[0]
            if action == "get_live_categories":
                body = json.dumps(CATEGORIES)
            elif action == "get_live_streams":
                body = json.dumps(STREAMS)
            else:
                body = json.dumps({"user_info": {"auth": 1}})
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(body.encode())
            return
        if parsed.path.startswith("/live/"):
            # HLS fixtures live under testdata/live/, not at repo root.
            self.path = "/testdata" + parsed.path
        super().do_GET()


if __name__ == "__main__":
    http.server.ThreadingHTTPServer(("127.0.0.1", PORT), Handler).serve_forever()
