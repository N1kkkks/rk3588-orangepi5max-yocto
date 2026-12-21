SUMMARY = "Orange Pi 5 Max Rockchip 6.1 BSP Kernel"
SECTION = "kernel"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=6bc538ed5bd9a7fc9398086aedcd7e46"

inherit kernel externalsrc

DEPENDS += "openssl-native lz4-native bc-native"

EXTERNALSRC = "${TOPDIR}/../linux-orangepi-6.1"
PV = "6.1"

COMPATIBLE_MACHINE = "orangepi-5-plus"

EXTRA_OEMAKE += "KCFLAGS=-Wno-error"

do_configure:prepend() {
    rm -f ${B}/.config ${WORKDIR}/defconfig
    cp ${S}/arch/arm64/configs/rockchip_linux_defconfig ${WORKDIR}/defconfig
}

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