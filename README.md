# Yocto for Orange Pi 5 Max (RK3588)

This repository contains the Yocto Project (`scarthgap` / 5.0 LTS) layer, configuration files, and Linux 6.1 BSP kernel/device-tree adaptations for building `core-image-minimal` on the **Orange Pi 5 Max**.

## Contents
- `meta-orangepi5max/`: Custom Yocto layer with `linux-orangepi_6.1.bb` (using `externalsrc` on Orange Pi's `orange-pi-6.1-rk35xx` branch, enabling `FB`/`DRM_FBDEV_EMULATION`/`FRAMEBUFFER_CONSOLE` and disabling `FIQ_DEBUGGER` for `/dev/ttyS2`).
- `conf/`: `local.conf` and `bblayers.conf` for `build-orangepi`.
- `dts/rk3588-orangepi-5-max.dts`: Adapted device tree (disables `&gpu` to avoid Mali probe deadlock in minimal image and switches console from `fiq_debugger` to `uart2`).
- `patches/kernel-changes.patch`: Git diff against `orangepi-xunlong/linux-orangepi` (`orange-pi-6.1-rk35xx`).

## Upstream Layers (`scarthgap`)
- `poky`: `https://git.yoctoproject.org/poky` (`-b scarthgap`)
- `meta-rockchip`: `https://git.yoctoproject.org/meta-rockchip` (`-b scarthgap`)
- `meta-arm`: `https://git.yoctoproject.org/meta-arm` (`-b scarthgap`)
- `meta-openembedded`: `https://git.openembedded.org/meta-openembedded` (`-b scarthgap`)
- Kernel source: `https://github.com/orangepi-xunlong/linux-orangepi.git` (`-b orange-pi-6.1-rk35xx`)
