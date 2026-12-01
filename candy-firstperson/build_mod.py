import glob
import os
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path


def resolve_mc_game_dir() -> Path:
    env_dir = os.environ.get("MC_GAME_DIR")
    if env_dir:
        return Path(env_dir)
    if os.name == "nt":
        return Path(os.environ.get("APPDATA", Path.home())) / ".minecraft"
    return Path.home() / ".minecraft"


def find_first(pattern: str, env_var: str | None = None) -> str:
    if env_var and os.environ.get(env_var):
        return os.environ[env_var]
    matches = sorted(glob.glob(pattern, recursive=True))
    if not matches:
        raise FileNotFoundError(
            f"Required JAR not found matching '{pattern}'. "
            f"Set MC_GAME_DIR{f' or {env_var}' if env_var else ''}."
        )
    return matches[-1]


def main() -> None:
    base = Path(__file__).resolve().parent
    src_dir = base / "src" / "main" / "java"
    res_dir = base / "src" / "main" / "resources"
    build_dir = base / "build"
    classes_dir = build_dir / "classes"
    libs_out = build_dir / "libs"

    if classes_dir.exists():
        shutil.rmtree(classes_dir)
    classes_dir.mkdir(parents=True, exist_ok=True)
    libs_out.mkdir(parents=True, exist_ok=True)

    java_files = [str(p) for p in src_dir.rglob("*.java")]
    print(f"Compiling {len(java_files)} Java files for candy-firstperson...")

    mc_dir = resolve_mc_game_dir()
    libs = glob.glob(str(mc_dir / "libraries" / "**" / "*.jar"), recursive=True)
    mc_jar = find_first(
        str(mc_dir / ".fabric" / "remappedJars" / "minecraft-1.21.1-*" / "client-intermediary.jar"),
        "MC_CLIENT_JAR",
    )
    fabric_api = find_first(
        str(mc_dir / "mods" / "fabric-api-*.jar"),
        "FABRIC_API_JAR",
    )

    cp = os.pathsep.join([mc_jar, fabric_api, *libs])
    cmd = [
        "javac",
        "-cp", cp,
        "-d", str(classes_dir),
        "-proc:none",
        "-encoding", "UTF-8",
        "--release", "21",
        *java_files,
    ]

    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        print("Compilation FAILED!")
        if res.stdout:
            print("STDOUT:", res.stdout)
        if res.stderr:
            print("STDERR:", res.stderr)
        sys.exit(1)

    print("Compilation successful.")

    jar_path = libs_out / "candy-firstperson-1.0.0.jar"
    if jar_path.exists():
        jar_path.unlink()

    with zipfile.ZipFile(jar_path, "w", zipfile.ZIP_DEFLATED) as zf:
        for file_path in classes_dir.rglob("*"):
            if file_path.is_file():
                zf.write(file_path, file_path.relative_to(classes_dir))
        for file_path in res_dir.rglob("*"):
            if file_path.is_file():
                zf.write(file_path, file_path.relative_to(res_dir))

    print(f"JAR created: {jar_path} ({jar_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
