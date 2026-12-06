"""Package and verify the CI APK without signing-key access."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys


def sdk_signer():
    candidates = []
    for name in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        root = os.environ.get(name)
        if root:
            candidates.extend(Path(root).glob("build-tools/*/apksigner"))
    explicit = shutil.which("apksigner")
    if explicit:
        candidates.append(Path(explicit))
    candidates = [p for p in candidates if p.is_file() and os.access(p, os.X_OK)]
    if not candidates:
        raise RuntimeError("apksigner not found in installed Android SDK build-tools or PATH")
    def version(p):
        numbers = re.findall(r"\d+", p.parent.name)
        return tuple(map(int, numbers)), str(p)
    return max(candidates, key=version)


def fingerprint(output):
    # Older build-tools print "Signer #1"; build-tools 37 prints "V2 Signer".
    pattern = re.compile(
        r"^[ \t]*(?P<label>(?:V\d+(?:\.\d+)?[ \t]+)?Signer(?:[ \t]+#[ \t]*\d+)?)[ \t]*:?[ \t]+certificate[ \t]+SHA-256[ \t]+digest[ \t]*:[ \t]*(?P<digest>[a-fA-F0-9:]+)[ \t\r]*$",
        re.MULTILINE | re.IGNORECASE,
    )
    matches = list(pattern.finditer(output))
    if not matches:
        raise ValueError("No signer certificate SHA-256 in apksigner output")
    # Permit the same certificate reported once for each signing scheme;
    # reject multiple signers, conflicting certs or repeated scheme entries.
    schemes = set()
    digests = set()
    for match in matches:
        label = match.group("label").lower()
        number = re.search(r"#\s*(\d+)", label)
        if number and number.group(1) != "1":
            raise ValueError("Unexpected additional APK signer")
        scheme = label.split()[0] if label.startswith("v") else "legacy"
        if scheme in schemes:
            raise ValueError("Multiple signer entries for one signing scheme")
        schemes.add(scheme)
        digests.add(normalize_fingerprint(match.group("digest")))
    if len(digests) != 1:
        raise ValueError("Conflicting APK signer certificates")
    return digests.pop()


def normalize_fingerprint(value):
    value = re.sub(r"[:\s]", "", value).lower()
    if not re.fullmatch(r"[0-9a-f]{64}", value):
        raise ValueError("Invalid SHA-256 certificate fingerprint")
    return value


def metadata_apk(folder):
    metadata = json.loads((folder / "output-metadata.json").read_text(encoding="utf-8"))
    elements = metadata.get("elements", [])
    if len(elements) != 1:
        raise ValueError("Expected exactly one APK output")
    e = elements[0]
    version = e["versionName"]
    if not re.fullmatch(r"[A-Za-z0-9.-]+", version):
        raise ValueError("Unsafe or missing APK version name")
    if metadata.get("applicationId") != "vn.samsungautomation":
        raise ValueError("Unexpected APK application ID")
    name = e["outputFile"]
    if Path(name).name != name or not name.endswith(".apk"):
        raise ValueError("Unexpected APK filename")
    path = folder / name
    if not path.is_file():
        raise FileNotFoundError(path)
    return version, path


def main():
    kind = os.environ.get("SA_SIGNING_KIND", "")
    if kind not in ("debug", "stable-signed-test"):
        raise ValueError("Unexpected signing mode")
    version, source = metadata_apk(Path("app/build/outputs/apk/debug"))
    name = f"samsung-automation-{version}-{kind}"
    signer = sdk_signer()
    print(f"APK: {source}; apksigner: {signer}", flush=True)
    result = subprocess.run([str(signer), "verify", "--print-certs", str(source)],
                            stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, encoding="utf-8", errors="replace")
    print(result.stdout, flush=True)
    if result.returncode:
        raise RuntimeError(f"apksigner verification failed with exit {result.returncode}")
    actual = fingerprint(result.stdout)
    if kind == "stable-signed-test":
        expected = normalize_fingerprint(os.environ.get("SA_CERT_SHA256", ""))
        if actual != expected:
            raise ValueError("APK certificate fingerprint mismatch")
    dist = Path("dist")
    dist.mkdir(exist_ok=True)
    target = dist / f"{name}.apk"
    shutil.copyfile(source, target)
    (dist / "certificate.txt").write_text(result.stdout, encoding="utf-8")
    digest = hashlib.sha256(target.read_bytes()).hexdigest()
    (dist / "SHA256SUMS.txt").write_text(f"{digest}  {target.name}\n", encoding="utf-8")
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as f:
        f.write(f"name={name}\n")
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
        f.write(f"APK signing type: {kind}\n\nCertificate SHA-256: {actual}\n\nAPK SHA-256: {digest}\n")
    print(f"Verified {target}", flush=True)


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"::error::APK packaging failed: {type(exc).__name__}: {exc}", file=sys.stderr)
        sys.exit(1)
