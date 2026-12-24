"""Compiles the mod and the checks in test/, then runs one: python -I -X utf8 test/run.py <SystemTest json | BedTest | OreBodyTest>"""
import glob, os, subprocess, sys
HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.argv, args = [sys.argv[0]], sys.argv[1:]
sys.path.insert(0, HERE)
import build          # builds the jar and gives the class path
out = os.path.join(HERE, 'build', 'test')
os.makedirs(out, exist_ok=True)
cp = os.pathsep.join([os.path.join(HERE, 'build', 'classes')] + build.cp)
src = glob.glob(os.path.join(HERE, 'test', 'andesite', 'veins', '*.java'))
subprocess.run([build.JAVAC, '-encoding', 'UTF-8', '-proc:none', '-nowarn', '--release', '21', '-cp', cp, '-d', out] + src, check=True)
name = 'SystemTest' if args and args[0].endswith('.json') else 'BedTest' if args == ['BedTest'] else 'OreBodyTest'
subprocess.run([build.JAVA, '-cp', out + os.pathsep + cp, 'andesite.veins.' + name] + args, check=True)
