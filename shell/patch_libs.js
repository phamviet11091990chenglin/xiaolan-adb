const fs = require('fs');
const path = require('path');
const root = path.resolve(__dirname, '..');
const base = fs.readFileSync(path.join(root, 'base/libdfroot_orig.so'));
const openImg = fs.readFileSync(path.join(root, 'shell/open.bin'));
const closeImg = fs.readFileSync(path.join(root, 'shell/close.bin'));
const IMAGE_OFF = 0x1dda0; // .data+0x20, 448 bytes
if (base.length !== 125000) throw new Error('base size unexpected ' + base.length);
if (openImg.length !== 448 || closeImg.length !== 448) throw new Error('shell image size must be 448');
if (base.subarray(IMAGE_OFF, IMAGE_OFF + 7).toString('latin1') !== '/dev/df') {
  throw new Error('base image layout unexpected');
}

function makeOpen() {
  const b = Buffer.from(base);
  openImg.copy(b, IMAGE_OFF);
  return b;
}

function makeClose() {
  const b = makeOpen();
  closeImg.copy(b, IMAGE_OFF);
  function expect(off, hex, what) {
    const got = b.subarray(off, off + hex.length / 2).toString('hex');
    if (got !== hex) throw new Error(what + ' mismatch at 0x' + off.toString(16) + ': ' + got + ' != ' + hex);
  }
  function put(off, hex) { Buffer.from(hex, 'hex').copy(b, off); }
  // Close flow: always poll for a fixed window even if 5555 is already closed,
  // so the orphan-process trigger has time to make init execute the shellcode
  // (used for cleaning stale guard /dev/xo when auto-recovering an open failure).
  // b 0x1e738 (unconditional continue polling)
  expect(0x1a728, '80000034', 'cbz');
  put(0x1a728, '04000014');
  // result code initial value: mov w8,#2 -> mov w8,#0 (report success after window)
  expect(0x1a6d8, '48008052', 'mov w8,#2');
  put(0x1a6d8, '08008052');
  // poll loop bound 150 -> 30 iterations (~3s)
  const u = b.readUInt32LE(0x1a714);
  if (((u >> 10) & 0xfff) !== 0x96) throw new Error('loop bound unexpected');
  b.writeUInt32LE((((u & ~(0xfff << 10)) | (30 << 10)) >>> 0), 0x1a714);
  // messages, same byte length replacements
  function replStr(off, from, to) {
    const fromB = Buffer.from(from + '\0', 'utf8');
    const toB = Buffer.from(to + '\0', 'utf8');
    if (fromB.length !== toB.length) throw new Error('length mismatch');
    const got = b.subarray(off, off + fromB.length);
    if (!got.equals(fromB)) throw new Error('string mismatch at 0x' + off.toString(16));
    toB.copy(b, off);
  }
  replStr(0x19894, '等待 adbd 打开 5555……\n', '等待 adbd 关闭 5555……\n');
  replStr(0x195ee, 'ADB TCP 5555 已开启\n', 'ADB TCP 5555 已关闭\n');
  replStr(0x190a6, '超时：adbd 没有打开 5555（检查 logcat 和 dmesg）\n',
          '超时：adbd 没有关闭 5555（检查 logcat 和 dmesg）\n');
  return b;
}

const outDir = path.join(root, 'lib/arm64-v8a');
fs.writeFileSync(path.join(outDir, 'libdfroot.so'), makeOpen());
fs.writeFileSync(path.join(outDir, 'libdfroot_close.so'), makeClose());
console.log('libdfroot.so / libdfroot_close.so generated');
