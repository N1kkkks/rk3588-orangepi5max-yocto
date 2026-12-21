# Yocto for Orange Pi 5 Max (RK3588)

Complete Yocto (`scarthgap` / 5.0 LTS) workspace (without build artifacts) for building `core-image-minimal` on **Orange Pi 5 Max** with the Linux 6.1 BSP kernel.

> **Note:** All fixes below (8 GiB LPDDR5 RAM detection, RTL8125 2.5G Ethernet, expanded rootfs, and skipping connectivity check) are **already committed** in this repository.  
> The prebuilt files in `deploy-images/` are from an earlier snapshot (`20261217`) prior to these fixes — run `bitbake core-image-minimal` to generate the updated image.

## Quick Start

```bash
git clone git@github.com:N1kkkks/rk3588-orangepi5max-yocto.git yocto-orangepi-5-max
cd yocto-orangepi-5-max
source poky/oe-init-build-env build-orangepi
bitbake core-image-minimal
```

---

## Complete Fix Steps (Reference / Manual Reproduction)

### 1. Disable Yocto External Connectivity Check (Optional)

Avoid waiting ~3 minutes for `https://www.example.com/` timeout on first `bitbake` run. Add to `build-orangepi/conf/local.conf`:

```bitbake
CONNECTIVITY_CHECK_URIS = ""
```

### 2. Fix 8 GiB LPDDR5 Detected as 2 GiB (U-Boot 2024.01)

**Root cause:** In U-Boot 2024.01 `arch/arm/mach-rockchip/sdram.c`, `bk` is always computed as `3 - ((sys_reg2 >> SYS_REG_BK_SHIFT(ch)) & SYS_REG_BK_MASK)`. For **LPDDR5**, bit value `1` means **16 banks (`bk = 4`)**, so the calculated size is 4× smaller (8 GiB → 2 GiB).

#### 2.1 Unpack U-Boot Source and Inspect `sdram.c`

```bash
cd yocto-orangepi-5-max
source poky/oe-init-build-env build-orangepi

# Fetch & unpack U-Boot source only (no full build)
bitbake u-boot -c unpack

# Verify line 112 context before patching
nl -ba tmp/work/orangepi_5_plus-poky-linux/u-boot/2024.01/git/arch/arm/mach-rockchip/sdram.c | sed -n '100,120p'
```

#### 2.2 Create `u-boot_%.bbappend` in `meta-orangepi5max`

```bash
mkdir -p ../meta-orangepi5max/recipes-bsp/u-boot/files

cat << 'INNER_EOF' > ../meta-orangepi5max/recipes-bsp/u-boot/u-boot_%.bbappend
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI += "file://0001-rockchip-sdram-fix-lpddr5-bank-size.patch"
INNER_EOF
```

#### 2.3 Create Patch `0001-rockchip-sdram-fix-lpddr5-bank-size.patch`

Using Python ensures exact tab indentation:

```bash
python3 - << 'PY'
patch = (
    "From: marzarsh <marzarsh@local>\n"
    "Subject: [PATCH] rockchip: sdram: fix LPDDR5 16-bank size calculation\n"
    "\n"
    "Upstream-Status: Backport\n"
    "\n"
    "---\n"
    " arch/arm/mach-rockchip/sdram.c | 5 ++++-\n"
    " 1 file changed, 4 insertions(+), 1 deletion(-)\n"
    "\n"
    "diff --git a/arch/arm/mach-rockchip/sdram.c b/arch/arm/mach-rockchip/sdram.c\n"
    "--- a/arch/arm/mach-rockchip/sdram.c\n"
    "+++ b/arch/arm/mach-rockchip/sdram.c\n"
    "@@ -109,7 +109,10 @@ size_t rockchip_sdram_size(phys_addr_t reg)\n"
    " \t\tcs0_col = 9 + (sys_reg2 >> SYS_REG_COL_SHIFT(ch) &\n"
    " \t\t\t  SYS_REG_COL_MASK);\n"
    " \t\tcs1_col = cs0_col;\n"
    "-\t\tbk = 3 - ((sys_reg2 >> SYS_REG_BK_SHIFT(ch)) & SYS_REG_BK_MASK);\n"
    "+\t\tif (dram_type == LPDDR5)\n"
    "+\t\t\tbk = 3 + ((sys_reg2 >> SYS_REG_BK_SHIFT(ch)) & SYS_REG_BK_MASK);\n"
    "+\t\telse\n"
    "+\t\t\tbk = 3 - ((sys_reg2 >> SYS_REG_BK_SHIFT(ch)) & SYS_REG_BK_MASK);\n"
    " \t\tif (version >= 2) {\n"
    " \t\t\tcs1_col = 9 + (sys_reg3 >> SYS_REG_CS1_COL_SHIFT(ch) &\n"
    " \t\t\t\t  SYS_REG_CS1_COL_MASK);\n"
)
p = "../meta-orangepi5max/recipes-bsp/u-boot/files/0001-rockchip-sdram-fix-lpddr5-bank-size.patch"
open(p, "w", encoding="utf-8", newline="\n").write(patch)
print("Patch written:", p)
PY
```

### 3. Enable Onboard 2.5G Ethernet (Realtek RTL8125)

**Root cause:** `rockchip_linux_defconfig` disables `CONFIG_R8125` by default. Additionally, Realtek's `r8125/Makefile` forces building `r8125.ko` as a loadable module even when set to `y`, and `core-image-minimal` does not install kernel modules by default.

#### 3.1 Enable `NET_VENDOR_REALTEK` and `R8125` in Kernel Recipe

In `meta-orangepi5max/recipes-kernel/linux/linux-orangepi_6.1.bb`, add `--enable NET_VENDOR_REALTEK` and `--enable R8125` inside `do_configure:append()`:

```bitbake
do_configure:append() {
    ${S}/scripts/config --file ${B}/.config \
        --enable FB \
        --enable DRM_FBDEV_EMULATION \
        --enable FRAMEBUFFER_CONSOLE \
        --enable FONT_SUPPORT \
        --enable FONTS \
        --enable FONT_8x16 \
        --enable NET_VENDOR_REALTEK \
        --enable R8125 \
        --disable FIQ_DEBUGGER
    oe_runmake -C ${S} O=${B} olddefconfig
}
```

### 4. Expand Rootfs `/` and Bundle `kernel-module-r8125`

Append to `build-orangepi/conf/local.conf`:

```bitbake
IMAGE_ROOTFS_EXTRA_SPACE = "524288"
IMAGE_INSTALL:append = " kernel-module-r8125"
CONNECTIVITY_CHECK_URIS = ""
```

- `IMAGE_ROOTFS_EXTRA_SPACE = "524288"` adds 512 MiB of free space to `/` (~678 MiB total).
- `IMAGE_INSTALL:append = " kernel-module-r8125"` installs and auto-loads `r8125.ko` on boot.

### 5. Verify Patch and Build the Image

```bash
cd yocto-orangepi-5-max
source poky/oe-init-build-env build-orangepi

# Verify U-Boot patch applies cleanly
bitbake u-boot -c cleansstate
bitbake u-boot -c patch

# Full image build
bitbake core-image-minimal
```

---

## Flashing to SD Card and Creating `data` Partition

Replace `/dev/sdX` with your actual SD card device (e.g. `/dev/sda`):

```bash
cd build-orangepi/tmp/deploy/images/orangepi-5-plus

# 1. Unmount existing partitions and flash image
sudo umount /dev/sdX* 2>/dev/null || true
sudo bmaptool copy core-image-minimal-orangepi-5-plus.rootfs.wic /dev/sdX

# 2. Relocate backup GPT to end of disk (required for onboard SPL)
sudo sgdisk -e /dev/sdX

# 3. Create partition 10 with remaining space and format as ext4
sudo sgdisk -n 10:0:0 -t 10:8300 -c 10:data /dev/sdX
sudo partprobe /dev/sdX
sudo mkfs.ext4 -F -L data /dev/sdX10
sync

# 4. Verify partition table
lsblk -o NAME,SIZE,FSTYPE,LABEL,PARTLABEL /dev/sdX
sudo sgdisk -v /dev/sdX
```

## Boot Verification

Connect serial console (`1500000 8N1`), log in as `root`, and verify:

```bash
free -h    # Should show ~7.5-7.7 GiB total RAM
df -h      # Should show / (~678 MiB total)
ip a       # Should show eth0 (RTL8125 2.5G Ethernet)
```
