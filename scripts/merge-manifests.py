#!/usr/bin/env python3
"""Merge dependency declarations for the standalone SDK build; Gradle uses AGP's merger."""
import sys,pathlib,xml.etree.ElementTree as E
E.register_namespace('android','http://schemas.android.com/apk/res/android')
E.register_namespace('tools','http://schemas.android.com/tools')
A='{http://schemas.android.com/apk/res/android}'
source,directory,output=map(pathlib.Path,sys.argv[1:])
root=E.parse(source).getroot();root.set('package','com.angel.caribbeantv');app=root.find('application')
def key(node):return node.tag,node.get(A+'name',node.get(A+'authorities',''))
for path in sorted(directory.glob('*/AndroidManifest.xml')):
 library=E.fromstring(path.read_text().replace('${applicationId}','com.angel.caribbeantv'))
 package=library.get('package','')
 for node in library:
  if node.tag in ['uses-permission','uses-permission-sdk-23','uses-feature']:
   if not any(key(old)==key(node) for old in root):root.append(node)
  if node.tag=='queries':
   queries=root.find('queries')
   if queries is None:queries=E.SubElement(root,'queries')
   for child in node:
    if not any(key(old)==key(child) for old in queries):queries.append(child)
  if node.tag!='application':continue
  for component in node:
   if component.tag not in ['activity','activity-alias','service','receiver','provider','meta-data','uses-library']:continue
   name=component.get(A+'name','')
   if name.startswith('.'):component.set(A+'name',package+name)
   if component.tag in ['activity','service','receiver'] and component.find('intent-filter') is not None and component.get(A+'exported') is None:component.set(A+'exported','false')
   if not any(key(old)==key(component) for old in app):app.append(component)
output.write_text(E.tostring(root,encoding='unicode'))
