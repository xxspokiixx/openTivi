"""Convert the VOD assets captured from Mi Hogar TV into a compact app asset."""

import json
from pathlib import Path

SRC = Path(r'C:\Users\xxspokiixx\AppData\Local\Temp\opencode\mhtv\vod_assets2.json')
OUT = Path(__file__).resolve().parent.parent / 'app' / 'src' / 'main' / 'assets' / 'xugar_vod.json'

items = json.load(open(SRC, encoding='utf-8'))
clean = []
for a in items:
    posters = a.get('posterList') or []
    icon = next((p.get('fileUrl') for p in posters if p.get('fileType') == 'icon'), '')
    backdrop = next((p.get('fileUrl') for p in posters if p.get('fileType') in ('poster', 'stage')), '')
    clean.append({
        'id': a.get('contentId', ''),
        'name': a.get('name') or a.get('alias') or '',
        'alias': a.get('alias') or '',
        'type': a.get('programType') or 'movie',
        'category': (a.get('tags') or 'Otros').split(',')[0].strip() or 'Otros',
        'score': a.get('score') or '',
        'year': (a.get('updateTime') or '')[:4],
        'director': a.get('director') or '',
        'cast': a.get('actorDisplay') or '',
        'plot': a.get('description') or '',
        'icon': icon,
        'backdrop': backdrop,
    })
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(clean, ensure_ascii=False, separators=(',', ':')), encoding='utf-8')
print('items', len(clean), 'bytes', OUT.stat().st_size)
