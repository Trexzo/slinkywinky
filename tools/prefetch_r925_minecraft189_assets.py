#!/usr/bin/env python3
"""R925: bounded official HTTPS Minecraft 1.8 (for 1.8.9) asset prefetch.

ForgeGradle 2.1 may request the legacy HTTP asset CDN, which returns 400.
This CI-only bridge stages the official Mojang 1.8 asset index and its
SHA1-verified object store in the exact ForgeGradle cache. It never writes
to a normal Minecraft gameDir and never asserts gameplay acceptance.
"""
import argparse
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import re
import tempfile
import time
from urllib.parse import urlparse
from urllib.request import Request, urlopen

INDEX_ID="1.8"
INDEX_SHA1="e264980ad255aad2174cbe4d674c102474ae5202"
INDEX_SIZE=94650
INDEX_URL=("https://launchermeta.mojang.com/mc/assets/1.8/"
           + INDEX_SHA1 + "/1.8.json")
ASSET_HOST="resources.download.minecraft.net"
OBJECT_LIMIT=32*1024*1024
TOTAL_LIMIT=140*1024*1024
OBJECT_COUNT_LIMIT=10000
HASH=re.compile(r"^[0-9a-f]{40}$")

def sha1(data):
    return hashlib.sha1(data).hexdigest()

def validate_index(index_bytes, enforce_pin=True):
    if not isinstance(index_bytes, bytes) or len(index_bytes)>500000:
        raise ValueError("R925 oversized or invalid official asset index")
    if enforce_pin and (len(index_bytes)!=INDEX_SIZE or
                        sha1(index_bytes)!=INDEX_SHA1):
        raise ValueError("R925 Minecraft 1.8 asset index SHA1/size mismatch")
    doc=json.loads(index_bytes.decode("utf-8"))
    rows=doc.get("objects")
    if not isinstance(rows,dict) or not rows or len(rows)>OBJECT_COUNT_LIMIT:
        raise ValueError("R925 missing/oversized asset index objects")
    distinct={}
    total=0
    for name,row in rows.items():
        if not isinstance(name,str) or not isinstance(row,dict):
            raise ValueError("R925 malformed asset entry")
        digest=row.get("hash")
        size=row.get("size")
        if not isinstance(digest,str) or not HASH.fullmatch(digest):
            raise ValueError("R925 invalid asset SHA1")
        if type(size) is not int or size<0 or size>OBJECT_LIMIT:
            raise ValueError("R925 invalid asset object size")
        if digest in distinct:
            if distinct[digest]!=size:
                raise ValueError("R925 inconsistent duplicated object size")
        else:
            distinct[digest]=size
            total+=size
            if total>TOTAL_LIMIT:
                raise ValueError("R925 unexpected total asset size")
    return sorted(distinct.items()),total

def request_https(url,cap,allowed_host):
    parsed=urlparse(url)
    if parsed.scheme!="https" or parsed.hostname!=allowed_host:
        raise ValueError("R925 non-Mojang or insecure asset URL")
    request=Request(url,headers={"User-Agent":"SlinkyR925-Forge189-CI/1"})
    with urlopen(request,timeout=12) as response:
        target=urlparse(response.geturl())
        if target.scheme!="https" or target.hostname!=allowed_host:
            raise ValueError("R925 unexpected asset redirect")
        data=response.read(cap+1)
    if len(data)>cap:
        raise ValueError("R925 asset response exceeded declared limit")
    return data

def verified_object(root,digest,size,fetcher=request_https):
    if not HASH.fullmatch(digest) or type(size) is not int or size<0 or size>OBJECT_LIMIT:
        raise ValueError("R925 invalid object hash/size")
    path=root/"objects"/digest[:2]/digest
    if path.is_file() and path.stat().st_size==size:
        if sha1(path.read_bytes())==digest:
            return False
    url="https://"+ASSET_HOST+"/"+digest[:2]+"/"+digest
    payload=None
    for attempt in range(2):
        try:
            payload=fetcher(url,size,ASSET_HOST)
            if len(payload)!=size or sha1(payload)!=digest:
                raise ValueError("R925 Mojang asset size/SHA1 mismatch "+digest)
            break
        except Exception:
            if attempt==1:raise
            time.sleep(.15)
    path.parent.mkdir(parents=True,exist_ok=True)
    name=None
    try:
        with tempfile.NamedTemporaryFile(dir=str(path.parent),prefix=".r925-",
                                         delete=False) as handle:
            name=handle.name
            handle.write(payload)
        os.replace(name,str(path))
    finally:
        if name is not None and os.path.exists(name):os.unlink(name)
    return True

def prefetch(root,fetcher=request_https,workers=12):
    root=Path(root)
    if workers<1 or workers>16:
        raise ValueError("R925 invalid worker cap")
    data=fetcher(INDEX_URL,INDEX_SIZE,
                 "launchermeta.mojang.com")
    rows,total=validate_index(data)
    index=root/"indexes"/(INDEX_ID+".json")
    # Index goes into the cache only after the actual official SHA1 passes.
    index.parent.mkdir(parents=True,exist_ok=True)
    name=None
    try:
        with tempfile.NamedTemporaryFile(dir=str(index.parent),
             prefix=".r925-index-",delete=False) as handle:
            name=handle.name
            handle.write(data)
        os.replace(name,str(index))
    finally:
        if name is not None and os.path.exists(name):os.unlink(name)
    downloaded=0
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
        futures=[pool.submit(verified_object,root,digest,size,fetcher)
                 for digest,size in rows]
        errors=[]
        for future in concurrent.futures.as_completed(futures):
            try:
                downloaded+=int(future.result())
            except Exception as error:
                if len(errors)<5:errors.append(str(error))
        if errors:
            raise RuntimeError("R925 official HTTPS asset failures: "+
                               "; ".join(errors))
    return len(rows),downloaded,total

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--asset-root",required=True)
    parser.add_argument("--profile",choices=("r861","r738","r1022","r1027"),default="r861")
    parser.add_argument("--workers",type=int,default=12)
    args=parser.parse_args()
    if os.getenv("GITHUB_ACTIONS")!="true":
        raise SystemExit("R925 GitHub Actions CI-only consent missing")
    if args.profile=="r861":
        if os.getenv("SLINKYWINKY_R861_ITEM_CI")!="1":
            raise SystemExit("R925 separate Item ESP CI admission required")
    elif args.profile=="r738":
        if os.getenv("SLINKYWINKY_R717_NO_HURT_GUI")!="1":
            raise SystemExit("R950 separate real-X11 No Hurt Cam CI consent required")
    elif args.profile=="r1022":
        if os.getenv("SLINKYWINKY_R1022_PLAYER_CI")!="1":
            raise SystemExit("R1022 separate Player ESP CI asset consent required")
    elif args.profile=="r1027":
        if os.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI")!="1":
            raise SystemExit("R1027 separate Player ESP screen CI asset consent required")
    else:
        raise SystemExit("R950 unknown bounded CI asset profile")
    root=Path(args.asset_root).expanduser().resolve()
    gradle=Path(os.environ.get("GRADLE_USER_HOME",
                 str(Path.home()/".gradle"))).expanduser().resolve()
    expected=gradle/"caches"/"minecraft"/"assets"
    if root!=expected:
        raise SystemExit("R925 refuses non-ForgeGradle cache path")
    try:
        n,downloaded,total=prefetch(root,workers=args.workers)
    except Exception as error:
        raise SystemExit("R925_OFFICIAL_HTTPS_ASSET_PREFETCH_FAIL "+
                         type(error).__name__+" "+str(error))
    print("R925_MINECRAFT_189_OFFICIAL_HTTPS_ASSETS_VERIFIED "+
          "profile="+args.profile+" "+
          "index=1.8 sha1="+INDEX_SHA1+
          " objects="+str(n)+" fetched="+str(downloaded)+
          " declaredBytes="+str(total)+
          " originalGameAssetsModified=0 originalClientParity=UNVERIFIED")
if __name__=="__main__":
    main()
