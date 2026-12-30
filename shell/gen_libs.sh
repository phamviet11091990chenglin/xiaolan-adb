#!/bin/sh
# 重新汇编 448 字节切换 shellcode，并生成开启 / 关闭原生库。
# 依赖：AArch64 交叉 binutils（as / ld / objcopy）与 Node.js。
# 普通环境：设置 AS / LD / OBJCOPY（默认 aarch64-linux-gnu-*）。
# Android / Termux：设置 BINUTILS_ROOT 指向包含 bin/as、bin/ld.bfd、bin/objcopy 的前缀。
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

if [ -n "${BINUTILS_ROOT:-}" ]; then
  export LD_LIBRARY_PATH="$BINUTILS_ROOT/lib${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  LINKER="${LINKER:-/system/bin/linker64}"
  run_as()      { "$LINKER" "$BINUTILS_ROOT/bin/as" "$@"; }
  run_ld()      { "$LINKER" "$BINUTILS_ROOT/bin/ld.bfd" "$@"; }
  run_objcopy() { "$LINKER" "$BINUTILS_ROOT/bin/objcopy" "$@"; }
else
  run_as()      { "${AS:-aarch64-linux-gnu-as}" "$@"; }
  run_ld()      { "${LD:-aarch64-linux-gnu-ld}" "$@"; }
  run_objcopy() { "${OBJCOPY:-aarch64-linux-gnu-objcopy}" "$@"; }
fi

for n in open close; do
  run_as shell/shellcode_$n.S -o shell/$n.o
  run_ld -T shell/link_shell.ld shell/$n.o -o shell/$n.elf
  run_objcopy -O binary shell/$n.elf shell/$n.bin
  rm -f shell/$n.o shell/$n.elf
done
node shell/patch_libs.js
