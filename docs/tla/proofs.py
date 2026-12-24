"""Check the occurrence proofs from scratch, without writing into the source tree."""

import os
from pathlib import Path
import platform
import shutil
import subprocess
import tempfile

VERSION = "1.6.0-pre"
RELEASES = {
    ("Darwin", "arm64"): "arm64-darwin",
    ("Linux", "x86_64"): "x86_64-linux-gnu",
    ("Linux", "aarch64"): "aarch64-linux-gnu",
}


def prover(work):
    if os.environ.get("TLAPM"):
        return Path(os.environ["TLAPM"]).resolve()
    host = platform.system(), platform.machine()
    if host not in RELEASES:
        raise SystemExit(f"Set TLAPM to the tlapm executable for {host}")
    target = RELEASES[host]
    url = f"https://github.com/tlaplus/tlapm/releases/download/{VERSION}/tlapm-{VERSION}-{target}.tar.gz"
    archive = work / "tlapm.tar.gz"
    print(f"Downloading TLAPM from {url}", flush=True)
    subprocess.run(["curl", "--fail", "--location", "--silent", "--show-error", "--retry", "3",
                    "--output", archive, url], check=True)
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
