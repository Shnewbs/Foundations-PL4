"""Exact 26.4.1 alpha-port and beta-RC release preflight, packaging and policy audit."""
import hashlib, json, os, re, subprocess, sys, zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
def eligible(status,event,ref,sha,head):
    version=status.get("version")
    if status.get("minecraft")!="26.4.1" or not isinstance(version,str):
        raise ValueError("Wrong target or version")
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._-]{1,99}",version):
        raise ValueError("Invalid version")
    if re.search(r"(?:^|[._-])(dev|nightly|snapshot)(?:$|[._-])",version,re.I):
        raise ValueError("Development source")
    if re.fullmatch(r"\d+\.\d+b\.\d+",version):
        # Ordinary beta, approved by the owner for this exact source. Not an RC clearance.
        if status.get("release_channel")!="beta" or status.get("beta_publication_approved") is not True:
            raise ValueError("Exact-source beta approval absent")
    elif re.fullmatch(r"\d+\.\d+a-port\.\d+",version):
        # Same maturity rule as every earlier first port: alpha after native gates. Never an RC.
        if status.get("release_channel")!="alpha":
            raise ValueError("Port previews must be marked alpha")
    elif not re.search(r"(?:^|[._-])rc(?:[._-]?\d+)?(?:$|[._-])",version,re.I):
        raise ValueError("Only alpha ports and RC betas are publishable")
    elif status.get("release_channel")!="beta" or status.get("rc_publication_cleared") is not True:
        raise ValueError("Exact-source RC clearance absent")
    if event!="push" or ref!="refs/tags/mc26.4.1-v"+version:
        raise ValueError("Wrong exact target/version tag or event")
    if not isinstance(sha,str) or not re.fullmatch(r"[0-9a-f]{40}",sha) or head!=sha:
        raise ValueError("Immutable tag source SHA mismatch")
    return version
def paths(v):
    d=ROOT/"build/libs"
    return [d/f"FoundationsPL4-26.4.1-{v}.jar",d/f"FoundationsPL4-26.4.1-{v}-sources.jar",
            d/f"FoundationsPL4-26.4.1-{v}-source.zip"]
def verify(v):
    expected={}
    for p in paths(v):
        if not p.is_file(): raise ValueError("Missing exact-target file "+p.name)
        with zipfile.ZipFile(p) as z:
            if z.testzip(): raise ValueError("Invalid ZIP CRC: "+p.name)
            if p.name.endswith(".jar") and not p.name.endswith("-sources.jar"):
                m=z.read("META-INF/neoforge.mods.toml").decode()
                if 'modId="foundations_pl4"' not in m or f'version="{v}"' not in m:
                    raise ValueError("Wrong native JAR metadata")
        expected[p.name]=hashlib.sha256(p.read_bytes()).hexdigest()
    actual={}
    for line in (ROOT/"build/libs/SHA256SUMS.txt").read_text(encoding="ascii").splitlines():
        digest,sep,name=line.partition("  ")
        if not sep or not re.fullmatch("[0-9a-f]{64}",digest) or name in actual:
            raise ValueError("Invalid checksum manifest entry")
        actual[name]=digest
    if expected!=actual: raise ValueError("Neighbor, extra or incorrect checksum asset")
def audit():
    w=ROOT/".github/workflows"
    r=(w/"release.yml").read_text()
    p=(w/"port-26.yml").read_text()
    if "mc26.4.1-v*" not in r or "release_2641_policy.py preflight" not in r or "--verify-tag" not in r:
        raise ValueError("Missing exact-source tag and immutable release policy")
    if "gh release upload" in r or "--clobber" in r or "upload_curseforge.py" in r:
        raise ValueError("Mutable or branch-local CurseForge publication")
    if "  publish:" in p or "contents: write" in p:
        raise ValueError("Native matrix must not publish")
    for f in w.glob("*.yml"):
        text=f.read_text()
        if "secrets." in text or (f.name!="release.yml" and "contents: write" in text):
            raise ValueError("Unexpected branch-local publisher "+f.name)
def main():
    command=sys.argv[1]
    if command=="audit":
        audit();print("PASS single 26.4.1 publisher and immutable exact target");return
    status=json.loads((ROOT/"BUILD_STATUS.json").read_text())
    head=subprocess.check_output(["git","rev-parse","HEAD"],cwd=ROOT,text=True).strip()
    v=eligible(status,os.getenv("GITHUB_EVENT_NAME"),os.getenv("GITHUB_REF"),os.getenv("GITHUB_SHA"),head)
    if command=="preflight":
        print("PASS exact 26.4.1 source/tag",head);return
    if command=="package":
        source=paths(v)[2];source.parent.mkdir(parents=True,exist_ok=True)
        subprocess.run(["git","archive","--format=zip","--output="+str(source),"HEAD"],cwd=ROOT,check=True)
        entries=paths(v)
        if not all(p.is_file() for p in entries): raise ValueError("Missing tested runtime/source artifacts")
        (ROOT/"build/libs/SHA256SUMS.txt").write_text(
            "".join(hashlib.sha256(p.read_bytes()).hexdigest()+"  "+p.name+"\n" for p in entries))
    if command in ("package","verify"): verify(v);print("PASS verified exact-target ZIP/JAR/checksum identities")
    else: raise ValueError("Unknown command")
if __name__=="__main__":
    try: main()
    except (ValueError,OSError,IndexError,zipfile.BadZipFile,KeyError,subprocess.CalledProcessError) as e:
        raise SystemExit("RC publication blocked: "+str(e)) from None
