# How to Install Rattle on Windows with WSL 2

Watch **How to Install Rattle on Windows** on the **JavaHandsOn** YouTube channel to understand the complete setup before running these commands.

## 1. Check WSL · PowerShell

```powershell
wsl --list --verbose
```

### If WSL is missing · PowerShell as Administrator

```powershell
wsl --install
```

### If WSL is installed but Ubuntu is missing

```powershell
wsl --install -d Ubuntu
```

### After restarting Windows and completing Ubuntu setup

```powershell
wsl --list --verbose
```

### Only if Ubuntu shows version 1

```powershell
wsl --set-version Ubuntu 2
```

## 2. Open Ubuntu · PowerShell

```powershell
wsl -d Ubuntu
```

## 3. System checks · Ubuntu

```bash
cd ~
pwd
cat /etc/os-release
free -h
nproc
uname -m
grep -m1 -o 'avx2' /proc/cpuinfo
df -h ~
```

## 4. Optional WSL settings from my laptop

### Ubuntu

```bash
exit
```

### PowerShell

```powershell
notepad "$env:USERPROFILE\.wslconfig"
```

### .wslconfig

```ini
[wsl2]
memory=10GB
processors=6
swap=12GB
```

### PowerShell

```powershell
wsl --shutdown
wsl -d Ubuntu
```

### Ubuntu

```bash
cd ~
free -h
nproc
```

## 5. Build tools · Ubuntu

```bash
sudo apt update
sudo apt install -y git curl build-essential \
  pkg-config libssl-dev musl-tools unzip
```

```bash
git --version
gcc --version
gcc --version | head -1
curl --version
make --version
musl-gcc --version
```

## 6. Rust, Cargo and Rustup

```bash
curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh
```

```bash
source "$HOME/.cargo/env"
rustc --version
cargo --version
rustup --version
```

## 7. Bazelisk and Bazel · x86_64

```bash
cd ~
base=https://github.com/bazelbuild/bazelisk/releases/download/v1.31.0
curl -fL "$base/bazelisk-amd64.deb" -o bazelisk-amd64.deb
hash=b66213551fc1c4e8a90de913332c538057fdc89b5bef31330284746b70d6c27f
echo "$hash  bazelisk-amd64.deb" | sha256sum -c -
```

### Only after the checksum returns OK

```bash
sudo apt install -y ./bazelisk-amd64.deb
which bazel
bazel --version
```

## 8. Clone Rattle

```bash
mkdir -p ~/development
cd ~/development
git clone https://github.com/anthropics/rattle.git
cd ~/development/rattle
ls -la
ls -A
```

## 9. Compiler directory and Rust target

```bash
cd rattle
pwd
ls -d compiler library examples
cat .bazelversion
bazel --version
ls -lh bootstrap.sh
(cd ../antt && rustup target add x86_64-unknown-linux-musl)
```

## 10. Build the Rattle compiler

```bash
cd ~/development/rattle/rattle
ls
set -o pipefail
time env JOBS=2 CARGO_BUILD_JOBS=2 \
  nice -n 10 taskset -c 0,1 ./bootstrap.sh \
  2>&1 | tee ~/rattle-build.log
```

## 11. Check build progress · Second Ubuntu terminal

```bash
tail -30 ~/rattle-build.log
```

## 12. Verify the completed build

```bash
cd ~/development/rattle/rattle
tail -5 ~/rattle-build.log
ls -lhn build/rattle
sha256sum build/rattle
```

## 13. Run the Rattle example

```bash
echo hello | bazel run --jobs=2 //tests/programs/cat
```

