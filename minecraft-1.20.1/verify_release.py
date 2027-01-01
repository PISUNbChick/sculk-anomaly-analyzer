"""Run after the standard Gradle build. Uses only Python's standard library."""
from pathlib import Path
import json
import struct
import zipfile
import zlib

root = Path(__file__).resolve().parent
res = root / 'src/main/resources'
assets = res / 'assets/sculk_analyzer'
data = res / 'data/sculk_analyzer'
devices = ('microscope', 'remote_sensor', 'monitoring_station', 'vibration_suppressor')


def read(path):
    return json.loads(path.read_text(encoding='utf-8'))


def png(path):
    raw = path.read_bytes()
    assert raw.startswith(b'\x89PNG\r\n\x1a\n'), path
    assert struct.unpack('>II', raw[16:24]) == (16, 16), path
    offset = 8
    while offset < len(raw):
        size = int.from_bytes(raw[offset:offset+4], 'big')
        end = offset + size + 8
        assert zlib.crc32(raw[offset+4:end]) == int.from_bytes(raw[end:end+4], 'big'), path
        offset = end + 4
    assert offset == len(raw) and raw[-8:-4] == b'IEND', path


meta = read(res/'fabric.mod.json')
version = meta['depends']['minecraft']
assert meta['version'] == '2.3.0+' + version
assert meta['license'] == 'All Rights Reserved'
suffix = 's' if version == '1.20.1' else ''
recipes = list((data/('recipe'+suffix)).glob('*.json'))
adv = data/('advancement'+suffix)/'recipes'
assert len(recipes) == 14
assert not list((res/'data/minecraft').glob('recipe*/*.json'))
signatures = set()
for file in recipes:
    obj = read(file)
    name = 'sculk_analyzer:' + file.stem
    assert obj['result'].get('id', obj['result'].get('item')) == name, file
    unlock, = adv.rglob(file.name)
    assert read(unlock)['rewards']['recipes'] == [name], unlock
    for target in (file, unlock):
        assert 'minecraft:sculk_catalyst' not in target.read_text(), target
    if 'pattern' in obj:
        table = {k: json.dumps(v, sort_keys=True) for k, v in obj['key'].items()}
        rows = tuple(tuple(table.get(c, '') for c in line) for line in obj['pattern'])
        key = min(rows, tuple(row[::-1] for row in rows))
        assert key not in signatures, file
        signatures.add(key)
assert 'minecraft:amethyst_shard' in (data/('recipe'+suffix)/'containment_chamber.json').read_text()
print(version, '14 recipes, 14 unlocks, no catalyst ingredient or duplicate shaped recipe')

ru = read(assets/'lang/ru_ru.json')
en = read(assets/'lang/en_us.json')
assert ru.keys() == en.keys(), ru.keys() ^ en.keys()
for key in ru:
    assert ru[key].count('%') == en[key].count('%'), key
for lang in (ru, en):
    assert len({lang['microscope.sculk_analyzer.type.'+str(i)] for i in range(6)}) == 6
for device in devices:
    for key in ('block.sculk_analyzer.'+device, 'block.sculk_analyzer.'+device+'.desc'):
        assert ru[key] and en[key]
    assert (data/('loot_table'+suffix)/'blocks'/(device+'.json')).is_file()
    if device != 'vibration_suppressor':
        assert read(assets/'models/item'/(device+'.json'))['parent'] == 'sculk_analyzer:block/'+device
    if not suffix:
        assert read(assets/'items'/(device+'.json'))['model']['model'] == 'sculk_analyzer:item/'+device
    variants = read(assets/'blockstates'/(device+'.json'))['variants']
    for direction in ('north','east','south','west'):
        assert any('facing='+direction in key for key in variants)
    for model in {entry['model'] for entry in variants.values()}:
        obj = read(assets/'models'/(model.split(':')[1]+'.json'))
        for texture in set(obj['textures'].values()):
            png(assets/'textures'/(texture.split(':')[1]+'.png'))
        for element in obj['elements']:
            assert all(0 <= a < b <= 16 for a,b in zip(element['from'],element['to']))
            assert all(face['texture'][1:] in obj['textures'] for face in element['faces'].values())
print('RU/EN keys, four device models, textures, rotations, drops and item assets verified')
archive=read(data/('loot_table'+suffix)/'chests/archive.json')
assert len(archive['pools'])==7
names=[entry['name'] for pool in archive['pools'] for entry in pool['entries']]
assert len(names)==35 and len(set(names))==35
assert all('archive.sculk_analyzer.record.'+str(i) in ru and 'archive.sculk_analyzer.record.'+str(i) in en for i in range(1,36))
assert not any(k.startswith('research.sculk_analyzer.chapter.') for k in en)
for name in names:
    assert (assets/'models/item'/(name.split(':')[1]+'.json')).is_file()
png(assets/'textures/item/archive_record.png')
assert (data/('structure'+suffix)/'echo_laboratory.nbt').read_bytes()[:2]==b'\x1f\x8b'
print('35 bilingual archive documents, seven non-overlapping loot pools and compressed laboratory template verified')


def instrument(model, low=0, high=16):
    obj = read(assets/'models'/(model+'.json'))
    for part in obj['elements']:
        for axis, (a, b) in enumerate(zip(part['from'], part['to'])):
            assert (low <= a < b <= high if axis == 1 else 0 <= a < b <= 16), part
        for face in part['faces'].values():
            assert all(0 <= n <= 16 for n in face['uv'])
            texture = obj['textures'][face['texture'][1:]]
            assert (assets/'textures'/(texture.split(':')[1]+'.png')).is_file()
    return obj


station = instrument('block/monitoring_station')
recorder = instrument('block/seismograph')
active = read(assets/'models/block/seismograph_active.json')
assert active['parent'] == 'sculk_analyzer:block/seismograph' and 'elements' not in active
assert any(face['texture'] == '#display_idle' for cube in recorder['elements'] for face in cube['faces'].values())
for obj in (recorder, active):
    strip = assets/'textures'/(obj['textures']['display_idle'].split(':')[1]+'.png')
    assert struct.unpack('>II', strip.read_bytes()[16:24]) == (16, 128)
    assert read(strip.with_suffix('.png.mcmeta'))['animation']['frametime'] > 0
assert recorder['textures']['display_idle'] != active['textures']['display_idle']
assert read(assets/'models/item/seismograph.json')['parent'] == 'sculk_analyzer:block/seismograph'
legacy = instrument('block/containment_chamber')
lower = instrument('block/containment_chamber_lower')
upper = instrument('block/containment_chamber_top')
item = instrument('item/containment_chamber', -8, 24)
for half in (lower, upper):
    assert any(face['texture'] == '#wide_glass' for e in half['elements'] for face in e['faces'].values())


def geometry(obj, offset=0, scale=1):
    return {e['name']: tuple((x, round(y*scale+offset, 5), z) for x, y, z in (e['from'], e['to']))
            for e in obj['elements']}


full = geometry(lower) | geometry(upper, 16)
assert full == geometry(legacy, scale=2) == geometry(item, 8)
assert len(full) == len(lower['elements']) + len(upper['elements'])
print('Station, animated trace, both chamber sections, legacy state and inventory model verified')

# The assembled computer and its four inventory parts must stay in sync.
def asset_model(path):
    model = read(assets/'models'/(path+'.json'))
    for key, value in model.get('textures', {}).items():
        if value.startswith('#'):
            assert value[1:] in model['textures'], path
        else:
            assert (assets/'textures'/(value.split(':')[1]+'.png')).is_file(), value
    for cube in model.get('elements', []):
        assert cube['name'] and all(-16 <= x < y <= 32 for x, y in zip(cube['from'], cube['to'])), path
        for face in cube['faces'].values():
            assert face['texture'][1:] in model['textures'], path
    return model


assembled = asset_model('block/analyzer')
assert asset_model('item/analyzer') == assembled
components = []
for name in ('monitor', 'pc', 'keyboard', 'mouse'):
    part = asset_model('block/'+name)
    inventory = asset_model('item/'+name)
    assert part['textures'] == inventory['textures']
    assert len(part['elements']) == len(inventory['elements'])
    for cube, icon in zip(part['elements'], inventory['elements']):
        assert cube['faces'] == icon['faces']
        for axis in range(3):
            assert abs((cube['to'][axis]-cube['from'][axis]) - (icon['to'][axis]-icon['from'][axis])) < 1e-5
    components.extend(part['elements'])
assert components == assembled['elements']
display = assets/'textures'/(assembled['textures']['display'].split(':')[1]+'.png')
assert struct.unpack('>II', display.read_bytes()[16:24]) == (32, 256)
assert read(display.with_suffix('.png.mcmeta'))['animation']['frametime'] > 0
table = [asset_model('block/laboratory_table_'+name) for name in ('left','center','right')]
assert len(table[1]['elements']) == 2
assert all(c['from'][1] >= 15 or c['from'][2] >= 15.8 for c in table[1]['elements'])
assert sum(len(p['elements']) for p in table) == len(asset_model('item/laboratory_table')['elements'])
assert asset_model('block/laboratory_table')['elements']
assert asset_model('item/journal')['parent'] == 'minecraft:item/generated'
scanner = asset_model('item/field_scanner')
# 26.3 rejects mixed item and block atlases in a single item model.
for path in (assets/'models/item').glob('*.json'):
    textures = read(path).get('textures', {}).values()
    assert len({value.split(':')[-1].split('/')[0] for value in textures if not value.startswith('#')}) <= 1, path
assert any(f['texture'] == '#lcd' for c in scanner['elements'] for f in c['faces'].values())
for name in ('vibration_suppressor', 'remote_sensor'):
    idle = asset_model('block/'+name)
    lit = asset_model('block/'+name+'_active')
    assert geometry(lit) == geometry(idle)
    assert any(f['texture'] == '#active' for c in lit['elements'] for f in c['faces'].values())
print('Modular computer, three-part table, scanner, journal, and active variants verified')

# Verify both suppressor halves, inventory alignment and one texel per model unit.
pair = {}
for segment, dy in [('lower', 0), ('top', 16)]:
    model = 'block/vibration_suppressor_'+segment
    section = instrument(model)
    active = instrument(model+'_active')
    assert geometry(section) == geometry(active)
    pair.update(geometry(section, dy))
    for obj in (section, active):
        for cube in obj['elements']:
            x, y, z = [b-a for a, b in zip(cube['from'], cube['to'])]
            for side, face in cube['faces'].items():
                u, v = (x, z) if side in ('up','down') else (z if side in ('east','west') else x, y)
                a, b, c, d = face['uv']
                assert abs(c-a-u) < 1e-5 and abs(d-b-v) < 1e-5
assert pair == geometry(instrument('item/vibration_suppressor', -8, 24), 8)
assert max(bounds[1][1] for bounds in pair.values()) == 32
print('Two-block suppressor and UV density verified')

import sys
if '--source-only' in sys.argv:
    print('Source-only checks complete; no built JAR or live client verified.')
    sys.exit(0)

jar = root / 'build/libs'  / ('sculk-anomaly-analyzer-'+meta['version']+'.jar')
with zipfile.ZipFile(jar) as archive:
    assert archive.testzip() is None
    names = archive.namelist()
    assert len(set(names)) == len(names)
    assert archive.read('LICENSE') == (root/'LICENSE').read_bytes()
    assert not any('GameTest' in name or name.endswith('.java') for name in names)
    assert set(json.loads(archive.read('fabric.mod.json'))['entrypoints']) == {'main','client'}
    for path in res.rglob('*'):
        if path.is_file():
            if path.suffix == '.json':
                read(path)
            name = path.relative_to(res).as_posix()
            if name == 'fabric.mod.json':
                assert json.loads(archive.read(name))['version'] == meta['version']
            elif name == 'sculk_analyzer.mixins.json':
                packaged=json.loads(archive.read(name)); refmap=packaged.pop('refmap'); assert refmap in names and packaged==read(path)
            else:
                assert archive.read(name) == path.read_bytes(), name
    for name in ['AnalyzerMod','Microscope','SculkGrowth','FieldNetwork','SpreadRules','ChamberScreen','JournalSession','ResearchScreen','ResearchProgress','ArchiveLore','ArchivePageItem','ResearchLab']:
        raw = archive.read('dev/sculk/analyzer/'+name+'.class')
        assert int.from_bytes(raw[6:8],'big') == (61 if suffix else 69)
print(jar.name, 'verified release metadata, bytecode, license, packaged resources and test isolation')

