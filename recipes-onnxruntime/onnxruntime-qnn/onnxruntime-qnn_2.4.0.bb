SUMMARY = "ONNX Runtime QNN Execution Provider Plugin"
DESCRIPTION = "Standalone ABI-stable plugin execution provider that brings Qualcomm \
hardware acceleration to ONNX Runtime via the Qualcomm AI Runtime SDK (QAIRT)."
HOMEPAGE = "https://github.com/onnxruntime/onnxruntime-qnn"

LICENSE = "MIT & Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=89126ed2f39aa3ae6e826e484e3f6f3c"

DEPENDS = " \
    microsoft-gsl \
    nlohmann-json \
    onnx \
    onnxruntime \
    protobuf \
    protobuf-native \
    qcom-qnn-sdk \
"

SRC_URI = "git://github.com/onnxruntime/onnxruntime-qnn.git;protocol=https;nobranch=1;name=ort-qnn \
    git://github.com/abseil/abseil-cpp.git;protocol=https;nobranch=1;name=abseil;destsuffix=abseil \
    git://github.com/dcleblanc/SafeInt.git;protocol=https;nobranch=1;name=safeint;destsuffix=safeint \
    git://github.com/google/flatbuffers.git;protocol=https;nobranch=1;name=flatbuffers;destsuffix=flatbuffers \
    file://0001-cmake-Rename-pkg-config-output-to-libonnxruntime_pr.patch \
    file://0002-QNN-EP-Fix-ORT-header-include-path-and-multiarch-li.patch \
"

SRCREV_FORMAT = "ort-qnn_abseil_safeint_flatbuffers"
SRCREV_ort-qnn      = "215ea95bd6df9ab24ba48193a6554dce8490337d"
SRCREV_abseil       = "255c84dadd029fd8ad25c5efb5933e47beaa00c7"
SRCREV_safeint      = "4cafc9196c4da9c817992b20f5253ef967685bf8"
SRCREV_flatbuffers  = "0100f6a5779831fa7a651e4b67ef389a8752bd9b"

CXXFLAGS:append = " -I${RECIPE_SYSROOT}/usr/include/onnxruntime"
CXXFLAGS:append = " -I${RECIPE_SYSROOT}/usr/share/qnn-sdk/include/Genie"

# Fix buildpaths QA issue: remap TMPDIR references in both debug info and
# string literals embedded in the compiled libraries.
CFLAGS:append   = " -ffile-prefix-map=${WORKDIR}=."
CXXFLAGS:append = " -ffile-prefix-map=${WORKDIR}=."

inherit cmake

S = "${WORKDIR}/git"
OECMAKE_SOURCEPATH = "${S}/cmake"

EXTRA_OECMAKE = " \
    -DCMAKE_BUILD_TYPE=RelWithDebInfo \
    -DCMAKE_FIND_ROOT_PATH=${STAGING_DIR_TARGET} \
    -DFETCHCONTENT_FULLY_DISCONNECTED=ON \
    -DFETCHCONTENT_SOURCE_DIR_ABSEIL_CPP=${WORKDIR}/abseil \
    -DFETCHCONTENT_SOURCE_DIR_SAFEINT=${WORKDIR}/safeint \
    -DFETCHCONTENT_SOURCE_DIR_FLATBUFFERS=${WORKDIR}/flatbuffers \
    -DONNX_CUSTOM_PROTOC_EXECUTABLE=${STAGING_BINDIR_NATIVE}/protoc \
    -Donnxruntime_BUILD_SHARED_LIB=ON \
    -Donnxruntime_BUILD_UNIT_TESTS=OFF \
    -Donnxruntime_DISABLE_RTTI=OFF \
    -Donnxruntime_ORT_HOME=${RECIPE_SYSROOT}/usr \
    -Donnxruntime_USE_QNN=ON \
    -Donnxruntime_QNN_HOME=${RECIPE_SYSROOT}/usr \
    -Donnxruntime_RUN_ONNX_TESTS=OFF \
"

# Onnxruntime builds optional objects using all instructionset
# extensions, which will get loaded at runtime after checking
# /proc/cpuinfo. OE forcing '-mcpu' makes that fail. This is a rare case
# of upstream doing a better job than OE, so disable forcing -mcpu in
# do_compile to work around this. Keep it in do_configure to ensure the
# default tuning is correct.
# This seems to only affect aarch64, regular arm, x86 and x86-64 just work.
TARGET_CC_ARCH:aarch64 = ""
do_compile:prepend:aarch64() {
    sed -E 's/-mcpu=[^ ]+//g' -i ${WORKDIR}/toolchain.cmake
}

# libonnxruntime_providers_qnn.so is a runtime plugin, not a development linker
# stub. Clean SOLIBSDEV and assign the file to the main package.
FILES_SOLIBSDEV = ""
FILES:${PN} += "${libdir}/libonnxruntime_providers_qnn.so"
