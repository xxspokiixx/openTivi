"""Build assets/mihogar.m3u from Mi Hogar TV's cached TV-Más catalogs.

The cached .bin files are AES/GZIP JSON written by the app under
files/tvmas/. Decrypt them with TvMasActivity.abrir's key before running,
then pass the resulting JSON files here. URLs in these catalogs are direct
HLS without expiring tokens.
"""

import json, sys
from pathlib import Path

OUTPUT = Path(__file__).resolve().parent.parent / 'app' / 'src' / 'main' / 'assets' / 'mihogar.m3u'


def main(paths):
    channels = {}
    for path in paths:
        data = json.load(open(path, encoding='utf-8'))
        cats = data.get('cats', [])
        for item in data.get('c', []):
            v = item.get('value', []) if isinstance(item, dict) else item
            if len(v) < 5:
                continue
            name = str(v[0]).strip()
            logo = str(v[1] or '')
            try:
                cat = cats[int(v[2][0])] if v[2] else 'Otros'
            except (ValueError, IndexError):
                cat = 'Otros'
            url = str(v[4] or '')
            # Only stable direct streams; signed URLs expire and cause visible 403s.
            if (not name or not url.startswith('http') or ('m3u8' not in url and '.ts' not in url)
                    or 'token=' in url or 'expired=' in url):
                continue
            key = (cat, name)
            channels.setdefault(key, (name, cat, logo, url))
    lines = ['#EXTM3U']
    for name, cat, logo, url in sorted(channels.values(), key=lambda c: (c[1].lower(), c[0].lower())):
        safe = name.replace('"', "'")
        lines.append('#EXTINF:-1 tvg-id="%s" tvg-name="%s" tvg-logo="%s" group-title="%s",%s' % (
            safe.replace(' ', '_').lower(), safe, logo, cat, safe))
        lines.append(url)
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text('\r\n'.join(lines) + '\r\n', encoding='utf-8', newline='\r\n')
    print('channels=%d -> %s' % (len(channels), OUTPUT))


if __name__ == '__main__':
    main(sys.argv[1:])
