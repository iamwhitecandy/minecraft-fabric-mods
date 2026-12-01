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

    java_files = [str(p).replace("\\", "/") for p in src_dir.rglob("*.java")]
    print(f"Compiling {len(java_files)} Java files for pointblank-physic-compat...")

    mc_dir = resolve_mc_game_dir()
    libs = glob.glob(str(mc_dir / "libraries" / "**" / "*.jar"), recursive=True)
    processed = glob.glob(str(mc_dir / ".fabric" / "processedMods" / "*.jar"))
    mods = glob.glob(str(mc_dir / "mods" / "*.jar"))
    mc_jar = find_first(
        str(mc_dir / ".fabric" / "remappedJars" / "minecraft-1.21.1-*" / "client-intermediary.jar"),
        "MC_CLIENT_JAR",
    )

    cp_list = [p.replace("\\", "/") for p in [mc_jar, *processed, *mods, *libs]]
    cp = os.pathsep.join(cp_list)

    # Use an argument file to avoid Windows command-line length limits (WinError 206).
    args_file = build_dir / "javac_args.txt"
    classes_str = str(classes_dir).replace("\\", "/")
    with args_file.open("w", encoding="utf-8") as f:
        f.write("-cp\n")
        f.write(f'"{cp}"\n')
        f.write("-d\n")
        f.write(f'"{classes_str}"\n')
        f.write("-proc:none\n")
        f.write("-encoding\n")
        f.write("UTF-8\n")
        f.write("--release\n")
        f.write("21\n")
        for jf in java_files:
            f.write(f'"{jf}"\n')

    res = subprocess.run(["javac", f"@{args_file}"], capture_output=True, text=True)
    if res.returncode != 0:
        print("Compilation FAILED!")
        if res.stdout:
            print("STDOUT:", res.stdout)
        if res.stderr:
            print("STDERR:", res.stderr)
        sys.exit(1)

    print("Compilation successful.")

    jar_path = libs_out / "pointblank-physic-compat-1.0.0.jar"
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
