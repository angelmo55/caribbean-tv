#!/usr/bin/env python3
"""Optional standalone build dependencies. Gradle resolves these automatically."""
import concurrent.futures,hashlib,json,pathlib,shutil,sys,urllib.request
root=pathlib.Path(__file__).resolve().parents[1]
base=pathlib.Path(sys.argv[1]).resolve() if len(sys.argv)>1 else root/'build/tv-deps'
out=root/'build/sender-deps';out.mkdir(parents=True,exist_ok=True)
lock=json.loads((root/'docs/cast-dependencies.json').read_text())
replaced={item['artifact'] for item in lock}|{'annotation','annotation-jvm'}
for file in base.iterdir():
 if file.suffix not in {'.aar','.jar'}:continue
 if any(file.name.startswith(name+'-') for name in replaced) and not file.name.startswith('annotation-jvm'):continue
 shutil.copy2(file,out/file.name)
def download(item):
 group,artifact,version,extension=[item[key] for key in ['group','artifact','version','extension']]
 file=out/(artifact+'-'+version+'.'+extension)
 if file.exists() and hashlib.sha256(file.read_bytes()).hexdigest()==item['sha256']:return
 repository='https://dl.google.com/dl/android/maven2/' if group.startswith(('androidx.','com.google.android.','com.google.firebase')) else 'https://repo.maven.apache.org/maven2/'
 url=repository+group.replace('.','/')+'/'+artifact+'/'+version+'/'+file.name
 content=urllib.request.urlopen(url,timeout=40).read()
 if hashlib.sha256(content).hexdigest()!=item['sha256']:raise RuntimeError('Dependency checksum mismatch: '+file.name)
 file.write_bytes(content)
with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:list(pool.map(download,lock))
print('Use LUMA_MEDIA3_DEPS='+str(out)+' with scripts/build.sh')
