# Yocto for Orange Pi 5 Max (RK3588)

Complete Yocto (`scarthgap` / 5.0 LTS) workspace (without build artifacts) for building `core-image-minimal` on **Orange Pi 5 Max** with the Linux 6.1 BSP kernel.

## Quick Start
```bash
git clone <this-repo-url> yocto-orangepi-5-max
cd yocto-orangepi-5-max
source poky/oe-init-build-env build-orangepi
bitbake core-image-minimal
```
