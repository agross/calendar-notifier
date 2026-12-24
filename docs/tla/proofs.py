"""Check the occurrence proofs from scratch, without writing into the source tree."""

import hashlib
import os
from pathlib import Path
import platform
import shutil
import subprocess
import tempfile

VERSION = "1.6.0-pre"
RELEASES = {
    ("Darwin", "arm64"): ("arm64-darwin", "e7d0470119585ab0733e5da73cf62cf1344ce2481181bc8b0a201bd55f56b890"),
    ("Linux", "x86_64"): ("x86_64-linux-gnu", "69f4850885ec9bbdb99c2e0947d945d2defccc0a26aef2d66ee73500188a37a7"),
    ("Linux", "aarch64"): ("aarch64-linux-gnu", "64488ac502aa81611611dfdd0fa8b435c257e13ab657aa4fc28d72bcf34f6179"),
}


def prover(work):
    if os.environ.get("TLAPM"):
        return Path(os.environ["TLAPM"]).resolve()
    host = platform.system(), platform.machine()
    if host not in RELEASES:
        raise SystemExit(f"Set TLAPM to the tlapm executable for {host}")
    target, expected = RELEASES[host]
    url = f"https://github.com/tlaplus/tlapm/releases/download/{VERSION}/tlapm-{VERSION}-{target}.tar.gz"
    archive = work / "tlapm.tar.gz"
    subprocess.run(["curl", "--fail", "--location", "--silent", "--show-error", "--retry", "3",
                    "--output", archive, url], check=True)
    if hashlib.sha256(archive.read_bytes()).hexdigest() != expected:
        raise SystemExit(f"SHA-256 mismatch for {url}")
    subprocess.run(["tar", "-xzf", archive, "-C", work], check=True)
    return work / "tlapm/bin/tlapm"


with tempfile.TemporaryDirectory() as directory:
    work = Path(directory)
    executable = prover(work)
    source = Path(__file__).parent
    shutil.copy(source / "OccurrenceCore.tla", work)
    for module in ("DismissalProof.tla", "IsolationProof.tla"):
        shutil.copy(source / module, work)
        subprocess.run([executable, "--strict", "--nofp", module], cwd=work, check=True)
