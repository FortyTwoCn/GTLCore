"""Incrementally compile the GTLCore terminal fix on the verified 269 sidefix.1 runtime."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[3]
COMPAT = 'aef43da5081e9b2f9e50d9cb7587714398072fce81ce4cf350439da13c749831'
SIDEFIX = '1f03467f0cd9fbfcb5f8060e0376da4b17a44a5c736e1c596c5c22ed9e02b608'
NAME = 'GTLCore-1.2.3.2-fix4-compat.5475d72-sidefix.2.jar'
GUI = 'org/gtlcore/gtlcore/mixin/ae2/gui/'
LAYOUT = 'assets/ae2/screens/wtlib/modify_wireless_pattern_encoding_terminal.json'
CLASSES = ('StyleManagerMixin', 'CraftConfirmScreenMixin')


def digest(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()


def make_classpath(path, jars):
    # A manifest avoids long Windows command lines and non-ASCII javac argument files.
    value = 'Class-Path: ' + ' '.join(p.resolve().as_uri() for p in jars)
    lines = [value[i:i+68] for i in range(0, len(value), 68)]
    with zipfile.ZipFile(path, 'w') as z:
        z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\n' + '\r\n '.join(lines) + '\r\n\r\n')


def build(jdk, libs, mods, base, output):
    original_hash = digest(base)
    if original_hash not in (COMPAT, SIDEFIX):
        raise ValueError('Expected GTLCore 5475d72 or its sidefix.1 build. Check SHA-256 in README.md.')
    output.mkdir(parents=True, exist_ok=True)
    dest = output / NAME
    if dest.exists():
        raise FileExistsError(dest)
    exe = '.exe' if os.name == 'nt' else ''
    javac, java = (jdk.resolve() / 'bin' / (tool + exe) for tool in ('javac', 'java'))
    client, = libs.rglob('neoforge-21.1.269-client.jar')
    universal, = libs.rglob('neoforge-21.1.269-universal.jar')
    srg, = libs.rglob('client-1.21.1-*-srg.jar')
    ae2, = mods.glob('*appliedenergistics2-19.2.20.jar')
    ldlib, = mods.glob('*ldlib-1.0.41-sidefix.1.jar')
    mixin, = libs.rglob('sponge-mixin-0.16.4+mixin.0.8.7.jar')
    other = sorted(p for p in libs.rglob('*.jar') if p.name.startswith(
        ('brigadier-', 'datafixerupper-', 'guava-', 'jspecify-', 'mergetool-', 'loader-', 'joml-', 'fastutil-', 'gson-')))
    with tempfile.TemporaryDirectory(dir=output) as temp:
        tmp = Path(temp)
        classpath = tmp / 'classpath.jar'
        make_classpath(classpath, [client, universal, srg, ae2, ldlib, base, mixin, *other])
        source = ROOT / 'src/main/java' / GUI
        test = ROOT / 'src/test/java' / GUI / 'StyleManagerRoutingTest.java'
        subprocess.run([javac, '-J-XX:ActiveProcessorCount=2', '--release', '21', '-proc:none', '-encoding', 'UTF-8',
                        '-cp', classpath, '-d', tmp, *(source / (n + '.java') for n in CLASSES), test], check=True)
        subprocess.run([java, '-XX:ActiveProcessorCount=2', '-cp', str(tmp) + os.pathsep + str(classpath),
                        GUI.replace('/', '.') + 'StyleManagerRoutingTest'], check=True)

        changes = {GUI + n + '.class': (tmp / GUI / (n + '.class')).read_bytes() for n in CLASSES}
        layout = (ROOT / 'src/main/resources' / LAYOUT).read_text('utf8')
        json.loads(layout)
        changes[LAYOUT] = layout.encode('utf8')
        if original_hash == COMPAT:
            # Bring forward the dedicated-server separation from sidefix.1.
            config = Path(__file__).resolve().parents[1] / 'resources/gtlcore.mixin.json'
            manifest = config.read_text('utf8')
            json.loads(manifest)
            changes['gtlcore.mixin.json'] = manifest.replace('\n', '\r\n').encode('utf8')
        artifact = tmp / NAME
        with zipfile.ZipFile(base) as original:
            with zipfile.ZipFile(artifact, 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as out:
                for name in original.namelist():
                    entry = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
                    entry.create_system = 3
                    out.writestr(entry, changes[name] if name in changes else original.read(name),
                                 compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
            with zipfile.ZipFile(artifact) as rebuilt:
                if rebuilt.testzip() is not None or original.namelist() != rebuilt.namelist():
                    raise ValueError('JAR integrity check failed')
                if {n for n in original.namelist() if original.read(n) != rebuilt.read(n)} != set(changes):
                    raise ValueError('Unexpected changes in compatibility build')
        artifact.rename(dest)
    print(digest(dest), NAME)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for flag in ('jdk', 'libraries', 'mods', 'base', 'output'):
        parser.add_argument('--' + flag, type=Path, required=True)
    args = parser.parse_args()
    build(args.jdk, args.libraries, args.mods, args.base, args.output)
