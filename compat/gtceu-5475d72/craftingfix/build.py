"""Compile and test the AE2 scheduler fix against a GTLCore sidefix.2 dedicated server."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[3]
BASE_SHA256 = 'ff848cc7f7e9cbb059876c1a2f4acadf4c33987802f94da0e078a390eca5b525'
NAME = 'GTLCore-1.2.3.2-fix4-compat.5475d72-sidefix.3.jar'
MIXIN = 'org/gtlcore/gtlcore/mixin/ae2/crafting/CraftingCalculationMixin'


def build(jdk, libraries, mods, base, output):
    if hashlib.sha256(base.read_bytes()).hexdigest() != BASE_SHA256:
        raise ValueError('Expected the 5475d72 sidefix.2 JAR. Check SHA-256 in README.md.')
    output.mkdir(parents=True, exist_ok=True)
    dest = output / NAME
    if dest.exists():
        raise FileExistsError(dest)

    suffix = '.exe' if os.name == 'nt' else ''
    javac, java = (jdk.resolve() / 'bin' / (tool + suffix) for tool in ('javac', 'java'))
    ae2, = mods.glob('*appliedenergistics2-19.2.20.jar')
    server, = libraries.rglob('neoforge-21.1.269-server.jar')
    universal, = libraries.rglob('neoforge-21.1.269-universal.jar')
    srg, = libraries.rglob('server-1.21.1-*-srg.jar')
    deps = sorted(p for p in libraries.rglob('*.jar') if p.name.startswith((
        'asm-9.', 'asm-tree-9.', 'sponge-mixin-0.16.', 'guava-32.', 'log4j-api-',
        'fastutil-', 'brigadier-', 'datafixerupper-', 'mergetool-', 'loader-4.', 'joml-')))
    cp = os.pathsep.join(map(str, [server, universal, srg, ae2, base, *deps]))

    with tempfile.TemporaryDirectory(dir=output) as temp:
        tmp = Path(temp)
        classes = tmp / 'classes'
        tests = tmp / 'tests'
        compile_cmd = [javac, '--release', '21', '-encoding', 'UTF-8', '-g', '-proc:none']
        subprocess.run([*compile_cmd, '-cp', cp, '-d', classes,
                        ROOT / 'src/main/java' / (MIXIN + '.java')], check=True)
        runtime = str(classes) + os.pathsep + cp
        subprocess.run([*compile_cmd, '-cp', runtime, '-d', tests,
                        ROOT / 'src/test/java' / (MIXIN + 'Test.java')], check=True)
        subprocess.run([java, '-cp', str(tests) + os.pathsep + runtime,
                        MIXIN.replace('/', '.') + 'Test'], check=True, timeout=30)

        # Keep javac's enum switch table together with the class that uses it.
        changes = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob('*.class')}
        if set(changes) != {MIXIN + '.class', MIXIN + '$1.class'}:
            raise ValueError('Unexpected compiler output')
        artifact = tmp / NAME
        with zipfile.ZipFile(base) as old:
            with zipfile.ZipFile(artifact, 'w') as out:
                for name in old.namelist():
                    entry = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
                    entry.create_system = 3
                    data = changes[name] if name in changes else old.read(name)
                    out.writestr(entry, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
            with zipfile.ZipFile(artifact) as new:
                if new.namelist() != old.namelist() or new.testzip() is not None:
                    raise ValueError('JAR integrity check failed')
                for name in old.namelist():
                    if new.read(name) != (changes[name] if name in changes else old.read(name)):
                        raise ValueError('Unexpected JAR content in ' + name)
        artifact.rename(dest)
    print(hashlib.sha256(dest.read_bytes()).hexdigest(), NAME)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for flag in ('jdk', 'libraries', 'mods', 'base', 'output'):
        parser.add_argument('--' + flag, type=Path, required=True)
    build(**vars(parser.parse_args()))
