"""Generate both stable GitHub release descriptors from the signed APKs."""
import argparse
import hashlib
import json
import re
import shutil
import subprocess
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument('directory', type=Path)
parser.add_argument('version')
parser.add_argument('notes')
args = parser.parse_args()
if not re.fullmatch(r'\d+\.\d+\.\d+',args.version) or len(args.notes.encode())>700:
    parser.error('Use a numeric x.y.z version and short release notes')
for edition, suffix in [('full',''),('lite','.lite')]:
    apk=args.directory/f'stillframe-{edition}-{args.version}.apk'
    cert=subprocess.check_output(['apksigner','verify','--print-certs',apk],text=True)
    if '40eb37dc81935da946def11e1167d2d3b4bcabadb8c012d9382510ec2acb8386' not in cert:
        raise ValueError('Unexpected signing certificate')
    info=subprocess.check_output(['aapt','dump','badging',apk],text=True)
    pkg,code,name=re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'",info).groups()
    if pkg!='dev.stillframe.tv'+suffix or name!=args.version or 'application-debuggable' in info:
        raise ValueError('Wrong package, version or build type')
    release=dict(package=pkg,code=int(code),version=name,notes=args.notes,
                 sha256=hashlib.sha256(apk.read_bytes()).hexdigest())
    (args.directory/f'{edition}.json').write_text(json.dumps(release,indent=2)+'\n')
    # Keep the same download address for TV remotes across releases.
    shutil.copyfile(apk,args.directory/f'stillframe-{edition}.apk')
