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
assert meta['version'] == '2.0.0+' + version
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

jar = root / 'build/libs' / ('sculk-anomaly-analyzer-'+meta['version']+'.jar')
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
            else:
                assert archive.read(name) == path.read_bytes(), name
    for name in ['AnalyzerMod','Microscope','SculkGrowth','FieldNetwork','SpreadRules','ChamberScreen']:
        raw = archive.read('dev/sculk/analyzer/'+name+'.class')
        assert int.from_bytes(raw[6:8],'big') == (61 if suffix else 69)
print(jar.name, 'verified release metadata, bytecode, license, packaged resources and test isolation')
