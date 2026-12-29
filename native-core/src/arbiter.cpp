#include "kortex/arbiter.hpp"
#include "kortex/kortex_c.h"
#include "kortex/rag_vault.hpp"

#include <cerrno>
#include <cstdio>
#include <cstring>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>

namespace kortex {

namespace {

// Compact ~250-token SLOT_1_KERNEL pinned prompt prefix for KV-cache reuse across turns.
constexpr const char kSlot1KernelCheatSheet[] =
    "[SLOT_1_KERNEL:IRIDIUM_v1]\n"
    "SIGILS: %N=scalar #N=128b-NEON @N=:noalias-ptr u1..u63 SI:[m,s,kg,N]\n"
    "MEM: vload vstore load store p0_ld p0_st bfx bfi prefetch\n"
    "VEC: vadd vsub vmul vdiv vfma vdiv~ vrsqrt~ vsplat vmin vmax vdot vhsum\n"
    "INT: add sub mul shl shr and or xor\n"
    "CTL: sel cmp_lt cmp_eq loop loop_end call_ir call_host ret\n"
    "RULES:\n"
    "1. Polish fixed-arity SSA: = #r op a b\n"
    "2. Pin loop-invariant dt/g in @page0 (x28) via p0_ld\n"
    "3. Mark hot loops @stream @unroll 4; avoid branches via cmp_lt + sel\n"
    "4. Guard vdiv denominators or emit fast NR vrsqrt~\n"
    "5. Keep all pointer strides 16B aligned; 0 heap alloc inside kernels\n"
    "EX: fn step @0f:y @1f:vy %0i:n = #0f p0_ld 0 = #1f p0_ld 16 @stream @unroll 4 "
    "loop %1i 0 %0i:n 4 = #2f vload @1f:vy %1i = #3f vfma #2f #1f #0f "
    "vstore @1f:vy %1i #3f\n";

uint32_t fnv1a_32(const uint8_t* bytes, size_t len) noexcept {
    uint32_t hash = 0x811C9DC5U;
    for (size_t i = 0; i < len; ++i) {
        hash ^= bytes[i];
        hash *= 0x01000193U;
    }
    return hash;
}

bool write_all(int fd, const void* buf, size_t len) noexcept {
    const uint8_t* ptr = static_cast<const uint8_t*>(buf);
    size_t remaining = len;
    while (remaining > 0) {
        const ssize_t n = ::write(fd, ptr, remaining);
        if (n <= 0) {
            if (n < 0 && errno == EINTR) {
                continue;
            }
            return false;
        }
        ptr += static_cast<size_t>(n);
        remaining -= static_cast<size_t>(n);
    }
    return true;
}

bool read_all(int fd, void* buf, size_t len) noexcept {
    uint8_t* ptr = static_cast<uint8_t*>(buf);
    size_t remaining = len;
    while (remaining > 0) {
        const ssize_t n = ::read(fd, ptr, remaining);
        if (n <= 0) {
            if (n < 0 && errno == EINTR) {
                continue;
            }
            return false;
        }
        ptr += static_cast<size_t>(n);
        remaining -= static_cast<size_t>(n);
    }
    return true;
}

}  // namespace

const char* slot1_iridium_kernel_cheatsheet() noexcept {
    return kSlot1KernelCheatSheet;
}

uint32_t estimate_slot1_tokens(const char* text) noexcept {
    if (text == nullptr) {
        return 0U;
    }
    const size_t len = std::strlen(text);
    // Conservative BPE ratio (~3.3 chars/token) bounded to SLOT_1_KERNEL budget.
    return static_cast<uint32_t>((len + 2U) / 3U);
}

int32_t SlotComposer::pin_slot1_kernel(const char* brains_dir, uint32_t* out_token_estimate) noexcept {
    if (brains_dir == nullptr || brains_dir[0] == '\0') {
        return KORTEX_ERR_INVALID_ARG;
    }

    // Ensure Layer 1-3 system brain is seeded before pinning KV prefix.
    const int32_t seed_rc = kortex_seed_system_brain(brains_dir);
    if (seed_rc != KORTEX_OK) {
        return seed_rc;
    }

    const char* cheat = slot1_iridium_kernel_cheatsheet();
    const size_t payload_len = std::strlen(cheat);
    const uint32_t checksum = fnv1a_32(reinterpret_cast<const uint8_t*>(cheat), payload_len);
    const uint32_t est_tokens = estimate_slot1_tokens(cheat);

    char kv_path[512];
    std::snprintf(kv_path, sizeof(kv_path), "%s/kernel_kv.bin", brains_dir);

    struct stat st {};
    if (::stat(kv_path, &st) == 0 && st.st_size == static_cast<off_t>(sizeof(KernelKvHeader) + payload_len)) {
        const int fd_r = ::open(kv_path, O_RDONLY);
        if (fd_r >= 0) {
            KernelKvHeader existing {};
            const bool hdr_ok = read_all(fd_r, &existing, sizeof(existing));
            ::close(fd_r);
            if (hdr_ok &&
                existing.magic == kKernelKvMagic &&
                existing.version == kKernelKvVersion &&
                existing.slot_id == static_cast<uint32_t>(SlotId::kSlot1Kernel) &&
                existing.payload_bytes == static_cast<uint32_t>(payload_len) &&
                existing.fnv1a_checksum == checksum) {
                pinned_tokens_ = existing.token_estimate;
                slot1_pinned_ = true;
                if (out_token_estimate != nullptr) {
                    *out_token_estimate = existing.token_estimate;
                }
                return KORTEX_OK;
            }
        }
    }

    KernelKvHeader hdr {};
    hdr.magic = kKernelKvMagic;
    hdr.version = kKernelKvVersion;
    hdr.slot_id = static_cast<uint32_t>(SlotId::kSlot1Kernel);
    hdr.token_estimate = est_tokens;
    hdr.payload_bytes = static_cast<uint32_t>(payload_len);
    hdr.fnv1a_checksum = checksum;

    const int fd_w = ::open(kv_path, O_CREAT | O_WRONLY | O_TRUNC, 0644);
    if (fd_w < 0) {
        return KORTEX_ERR_MMAP_FAILED;
    }
    const bool ok = write_all(fd_w, &hdr, sizeof(hdr)) && write_all(fd_w, cheat, payload_len);
    (void)::fsync(fd_w);
    ::close(fd_w);
    if (!ok) {
        return KORTEX_ERR_MMAP_FAILED;
    }

    pinned_tokens_ = est_tokens;
    slot1_pinned_ = true;
    if (out_token_estimate != nullptr) {
        *out_token_estimate = est_tokens;
    }
    return KORTEX_OK;
}

int32_t SlotComposer::load_kernel_kv(
    const char* brains_dir,
    void* out_buf,
    size_t out_cap,
    size_t* out_bytes
) const noexcept {
    if (brains_dir == nullptr || out_buf == nullptr || out_bytes == nullptr) {
        return KORTEX_ERR_INVALID_ARG;
    }
    char kv_path[512];
    std::snprintf(kv_path, sizeof(kv_path), "%s/kernel_kv.bin", brains_dir);

    const int fd = ::open(kv_path, O_RDONLY);
    if (fd < 0) {
        return KORTEX_ERR_CACHE_MISS;
    }
    KernelKvHeader hdr {};
    const bool hdr_ok = read_all(fd, &hdr, sizeof(hdr));
    if (!hdr_ok ||
        hdr.magic != kKernelKvMagic ||
        hdr.version != kKernelKvVersion ||
        hdr.payload_bytes > out_cap) {
        ::close(fd);
        return KORTEX_ERR_BLACKBOX_CORRUPT;
    }
    const bool body_ok = read_all(fd, out_buf, hdr.payload_bytes);
    ::close(fd);
    if (!body_ok) {
        return KORTEX_ERR_BLACKBOX_CORRUPT;
    }
    if (fnv1a_32(static_cast<const uint8_t*>(out_buf), hdr.payload_bytes) != hdr.fnv1a_checksum) {
        return KORTEX_ERR_BLACKBOX_CORRUPT;
    }
    *out_bytes = hdr.payload_bytes;
    return KORTEX_OK;
}

}  // namespace kortex

extern "C" int32_t kortex_arbiter_pin_slot1_kernel(const char* brains_dir, uint32_t* out_token_estimate) {
    kortex::SlotComposer composer;
    return composer.pin_slot1_kernel(brains_dir, out_token_estimate);
}

extern "C" int32_t kortex_arbiter_load_kernel_kv(
    const char* brains_dir,
    void* out_buf,
    size_t out_cap,
    size_t* out_bytes
) {
    kortex::SlotComposer composer;
    return composer.load_kernel_kv(brains_dir, out_buf, out_cap, out_bytes);
}
