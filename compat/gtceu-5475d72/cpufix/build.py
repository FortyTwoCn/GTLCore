"""Compile and test GTLCore sidefix.4 using the 19.2.20 AE2 server libraries."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[3]
BASE_SHA256 = 'c2aeb4f52c061bef9c5757f751ee4dfef252d22b0d3e8fad11385aa7bff211d4'
NAME = 'GTLCore-1.2.3.2-fix4-compat.5475d72-sidefix.4.jar'
HERE = Path(__file__).resolve().parent
PACKAGE = 'org/gtlcore/gtlcore/'
MAIN = ('integration/ae2/crafting/CraftingJobSuspensionState', 'mixin/ae2/gui/CraftingCPUMenuMixin',
        'mixin/ae2/gui/CraftingCPUScreenMixin')
COMPAT = ('mixin/ae2/crafting/ExecutingCraftingJobMixin',)


def build(jdk, libraries, mods, base, output):
    if hashlib.sha256(base.read_bytes()).hexdigest() != BASE_SHA256:
        raise ValueError('Expected the 5475d72 sidefix.3 JAR. Check SHA-256 in README.md.')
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
        'fastutil-', 'brigadier-', 'datafixerupper-', 'mergetool-', 'loader-4.', 'joml-',
        'netty-buffer-', 'netty-common-', 'gson-', 'authlib-', 'jsr305', 'annotations-', 'slf4j-api-2.0.')))
    cp = os.pathsep.join(map(str, [server, universal, srg, ae2, base, *deps]))

    with tempfile.TemporaryDirectory(dir=output) as temp:
        tmp = Path(temp)
        classes = tmp / 'classes'
        tests = tmp / 'tests'
        compile_cmd = [javac, '--release', '21', '-encoding', 'UTF-8', '-g', '-proc:none']
        # The server lacks Minecraft's client classes. Isolate the headless test
        # doubles from production output, then check the resulting client references.
        fixtures = tmp / 'client'
        subprocess.run([*compile_cmd, '-cp', cp, '-d', fixtures,
                        *sorted((HERE / 'test/client').rglob('*.java'))], check=True)
        headless_cp = str(fixtures) + os.pathsep + cp
        # Recompile the menu with the state class: javac inlines its String constant.
        sources = [ROOT / 'src/main/java' / PACKAGE / (name + '.java') for name in MAIN]
        sources += [HERE / 'src' / PACKAGE / (name + '.java') for name in COMPAT]
        subprocess.run([*compile_cmd, '-cp', headless_cp, '-d', classes, *sources], check=True)

        changes = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob('*.class')}
        if set(changes) != {PACKAGE + name + '.class' for name in MAIN + COMPAT}:
            raise ValueError('Unexpected compiler output')

        artifact = tmp / NAME
        with zipfile.ZipFile(base) as old:
            entries = old.namelist()
            if not changes.keys() <= set(entries):
                raise ValueError('Unexpected base JAR contents')
            with zipfile.ZipFile(artifact, 'w') as out:
                for name in entries:
                    entry = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
                    entry.create_system = 3
                    data = changes[name] if name in changes else old.read(name)
                    out.writestr(entry, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
            with zipfile.ZipFile(artifact) as new:
                if new.namelist() != entries or new.testzip() is not None:
                    raise ValueError('JAR integrity check failed')
                for name in entries:
                    if new.read(name) != (changes[name] if name in changes else old.read(name)):
                        raise ValueError('Unexpected JAR content in ' + name)

        subprocess.run([*compile_cmd, '-cp', headless_cp, '-d', tests,
                        HERE / 'test/CraftingCPUActionsTest.java'], check=True)
        runtime = os.pathsep.join([str(tests), str(artifact), headless_cp])
        subprocess.run([java, '-cp', runtime, 'CraftingCPUActionsTest', ae2, artifact, base], check=True, timeout=30)
        artifact.rename(dest)
    print(hashlib.sha256(dest.read_bytes()).hexdigest(), NAME)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for flag in ('jdk', 'libraries', 'mods', 'base', 'output'):
        parser.add_argument('--' + flag, type=Path, required=True)
    build(**vars(parser.parse_args()))
