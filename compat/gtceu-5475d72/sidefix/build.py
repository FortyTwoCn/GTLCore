"""Prepare separate patched jars from known inputs, without touching a live instance."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent
ORIGINAL = {
    'core': ('aef43da5081e9b2f9e50d9cb7587714398072fce81ce4cf350439da13c749831',
             'GTLCore-1.2.3.2-fix4-compat.5475d72-sidefix.1.jar'),
    'gt': ('51c67d121d77d65c6e5e9118460b8ae1d1c07fd4875cc88b3eb913caf747f527',
           'gtceu-1.21.1-8.0.0-local.5475d72-sidefix.1.jar'),
    'ld': ('2acd41d8f5a26e3e7b7d355e407617a8e9f1e5410ce85d3e031acc2fe4442de9',
           'ldlib-1.0.41-sidefix.1.jar')
}
CLASSES = {
    'core': ['gtlcore.mixin.json'],
    'gt': ['com/gregtechceu/gtceu/' + name + '.class' for name in (
        'api/fluids/FluidBuilder', 'common/data/GTItems', 'common/data/GTMaterialBlocks',
        'common/data/GTMaterialItems', 'common/data/machines/GTMachineUtils')],
    'ld': ['com/lowdragmc/lowdraglib/gui/widget/' + name + '.class' for name in (
        'DraggableScrollableWidgetGroup', 'SceneWidget')]
}
UI = [
    'ae2.CPUSelectionListMixin', 'ae2.gui.CraftConfirmTableRendererMixin',
    'ae2.gui.ProcessingEncodingPanelMixin', 'ae2.gui.StyleManagerMixin',
    'extendedae.NumberInputFieldMixin'
]


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


EXPECTED = {
    "core": "4f494347c69afd51ace0b153b36d60c094a1029b32c3abae74bfcd48c94a5da1",
    "gt": "f8580d66eb30dce8ccf3a719ad5d94fc42e22deddc2fdb5eeea801be22011519",
    "ld": "f16143e07aee3f02a42d0e45b83f9e3f7368d32da3ee294fe36a70fa7b85b1c4"
}


def payload(jar):
    result = hashlib.sha256()
    for name in sorted(jar.namelist()):
        result.update(name.encode('utf8') + b'\0' + hashlib.sha256(jar.read(name)).digest())
    return result.hexdigest()


def fixed_mixins(raw):
    data = json.loads(raw)
    common, client = data['mixins'], data['client']
    before = sorted(common + client)
    for entry in UI:
        if common.count(entry) != 1 or entry in client:
            raise ValueError('Unexpected mixin config for ' + entry)
        common.remove(entry)
        client.append(entry)
    if before != sorted(common + client):
        raise ValueError('Mixin membership changed')
    # Preserve unrelated formatting and keys.
    text = raw.decode('utf8')
    nl = '\r\n' if '\r\n' in text else '\n'
    for entry in UI:
        text = text.replace('    "' + entry + '",' + nl, '')
    end = text.index(nl + '  ]', text.index('"client": ['))
    text = text[:end] + ''.join(',' + nl + '    "' + entry + '"' for entry in UI) + text[end:]
    if json.loads(text) != data:
        raise ValueError('Unexpected mixin layout')
    return text.encode('utf8')


def build(inputs, output, jdk, asm):
    if output.exists():
        raise FileExistsError('Specify a new output directory: ' + str(output))
    for key, src in inputs.items():
        if digest(src) != ORIGINAL[key][0]:
            raise ValueError('Not a supported unmodified input: ' + str(src))
    if not asm.is_file():
        raise FileNotFoundError(asm)
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        temp = Path(tmp)
        replacements = {}
        classes = []
        for key, src in inputs.items():
            with zipfile.ZipFile(src) as z:
                if len(z.namelist()) != len(set(z.namelist())) or any(n.upper().endswith(('.RSA','.SF','.DSA')) for n in z.namelist()):
                    raise ValueError('Signed or duplicate entries in ' + src.name)
                for name in CLASSES[key]:
                    raw = z.read(name)
                    path = temp / Path(name).name
                    replacements[name] = path
                    if key == 'core':
                        path.write_bytes(fixed_mixins(raw))
                    else:
                        path.write_bytes(raw)
                        classes.append(path)
        subprocess.run([str(jdk/'bin/java'), '-XX:ActiveProcessorCount=2', '-Dfile.encoding=UTF-8',
                        '-cp', str(asm), str(HERE/'ClientMethods.java'), *map(str, classes)], check=True)
        stage = temp / 'jars'
        stage.mkdir()
        for key, src in inputs.items():
            result = stage / ORIGINAL[key][1]
            with zipfile.ZipFile(src) as z, zipfile.ZipFile(result,'w',zipfile.ZIP_DEFLATED,compresslevel=3) as dest:
                for entry in z.infolist():
                    name = entry.filename
                    data = replacements[name].read_bytes() if name in CLASSES[key] else z.read(entry)
                    dest.writestr(name, data, compress_type=entry.compress_type, compresslevel=3)
            with zipfile.ZipFile(src) as z, zipfile.ZipFile(result) as check:
                if z.namelist() != check.namelist() or check.testzip() is not None:
                    raise ValueError('Bad jar structure')
                differences = {name for name in z.namelist() if z.read(name) != check.read(name)}
                if differences != set(CLASSES[key]):
                    raise ValueError('Unexpected changes ' + repr(differences))
                if payload(check) != EXPECTED[key]:
                    raise ValueError('Output differs from the tested 269 build: ' + key)
            print(result.name, digest(result), flush=True)
        stage.rename(output)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('gt','core','ld','output','jdk','asm'):
        parser.add_argument('--'+name,type=Path,required=True)
    args = parser.parse_args()
    build({k:getattr(args,k) for k in ORIGINAL}, args.output.resolve(), args.jdk, args.asm)
