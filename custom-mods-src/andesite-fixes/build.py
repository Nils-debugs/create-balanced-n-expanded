"""Builds the Andesite Fixes jar with plain javac. No Gradle, nothing is downloaded.

python -I -X utf8 build.py <folder with the mod jars of the pack> [<folder to copy the jar to> ...]

Needs JDK 21 and a NeoForge 21.1.266 instance installed by the Modrinth App: the script compiles against its game files.
JAVA_HOME picks another JDK, LAUNCHER_META another folder with the same layout as the app's meta folder.
"""
import glob, json, os, shutil, subprocess, sys, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
META = os.environ.get('LAUNCHER_META', os.path.join(os.environ.get('APPDATA', ''), 'ModrinthApp', 'meta')).replace('\\', '/')
JDK = os.path.join(os.environ['JAVA_HOME'], 'bin') if os.environ.get('JAVA_HOME') else (sorted(glob.glob('C:/Program Files/Eclipse Adoptium/jdk-21*/bin')) or [''])[-1]
JAVA, JAVAC = shutil.which('java', path=JDK or None), shutil.which('javac', path=JDK or None)
if not JAVAC: sys.exit('No JDK found. Install JDK 21 or set JAVA_HOME.')
NEO, MC = '21.1.266', '1.21.1-20240808.144430'
VERSION = '1.0.0'
TARGETS = ('create-1.21.1', 'sable-neoforge', 'create-aeronautics-bundled', 'bits_n_bobs', 'create_submarine', 'veil', 'linearbearing', 'tfmg', 'create_mobile_packages', 'sophisticatedcore')

libs = META + '/libraries/'
if not os.path.isdir(libs): sys.exit('No game files in %s. Install a NeoForge %s instance with the Modrinth App or set LAUNCHER_META.' % (META, NEO))
cp = [libs + 'net/neoforged/neoforge/%s/neoforge-%s-client.jar' % (NEO, NEO),
      libs + 'net/minecraft/client/%s/client-%s-srg.jar' % (MC, MC),
      libs + 'net/neoforged/neoforge/%s/neoforge-%s-universal.jar' % (NEO, NEO)]
for lib in json.load(open('%s/versions/1.21.1-%s/1.21.1-%s.json' % (META, NEO, NEO), encoding='utf8'))['libraries']:
    p = lib['name'].split('@')[0].split(':')
    f = '%s%s/%s/%s/%s-%s%s.jar' % (libs, p[0].replace('.', '/'), p[1], p[2], p[1], p[2], '-' + p[3] if len(p) > 3 else '')
    if os.path.exists(f) and f not in cp:
        cp.append(f)

out = os.path.join(HERE, 'build')
shutil.rmtree(out, ignore_errors=True)
os.makedirs(out + '/classes'); os.makedirs(out + '/libs')
for jar in glob.glob(sys.argv[1] + '/*.jar'):
    if not os.path.basename(jar).lower().startswith(TARGETS): continue
    cp.append(jar.replace('\\', '/'))
    with zipfile.ZipFile(jar) as z:                       # several of them carry the part that matters as a jar inside the jar
        for n in z.namelist():
            if n.endswith('.jar'):
                inner = out + '/libs/' + os.path.basename(n)
                open(inner, 'wb').write(z.read(n)); cp.append(inner.replace('\\', '/'))
src = sorted(glob.glob(HERE + '/src/main/java/**/*.java', recursive=True))
args = out + '/args.txt'
with open(args, 'w', encoding='utf8') as f:
    f.write('-encoding UTF-8 -proc:none -nowarn -Xlint:-options --release 21\n-cp "%s"\n-d "%s"\n' % (os.pathsep.join(cp), (out + '/classes').replace('\\', '/')))
    f.write('\n'.join('"%s"' % s.replace('\\', '/') for s in src))
if subprocess.run([JAVAC, '@' + args]).returncode:
    sys.exit('javac failed')

jar = os.path.join(out, 'andesite-fixes-%s.jar' % VERSION)
with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\nImplementation-Title: Andesite Fixes\r\nImplementation-Version: %s\r\n\r\n' % VERSION)
    for root in (out + '/classes', HERE + '/src/main/resources'):
        for d, _, files in os.walk(root):
            for n in sorted(files):
                p = os.path.join(d, n)
                z.write(p, os.path.relpath(p, root).replace('\\', '/'))
shutil.rmtree(out + '/libs')
print(jar, os.path.getsize(jar), 'bytes')
for target in sys.argv[2:]:
    for old in glob.glob(os.path.join(target, 'andesite-fixes-*.jar')):
        os.remove(old)
    shutil.copy(jar, target)
    print('copied to', target)
