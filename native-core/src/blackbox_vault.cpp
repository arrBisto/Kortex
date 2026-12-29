#include "kortex/iridium.hpp"
#include "kortex/rag_vault.hpp"

#include <chrono>
#include <cstdio>
#include <cstring>
#include <sys/mman.h>

namespace kortex {

namespace {
constexpr uint32_t kBlackBoxMagic = 0x4B525458U;  // 'KRTX'

uint32_t fnv1a_32(const uint8_t* bytes, size_t len) noexcept {
    uint32_t hash = 0x811C9DC5U;
    for (size_t i = 0; i < len; ++i) {
        hash ^= bytes[i];
        hash *= 0x01000193U;
    }
    return hash;
}
}  // namespace

BlackBoxRecorder::BlackBoxRecorder() noexcept = default;

KortexStatus BlackBoxRecorder::init(const char* dir_path) noexcept {
    if (dir_path == nullptr || dir_path[0] == '\0') {
        return KORTEX_ERR_INVALID_ARG;
    }
    char path[512];
    std::snprintf(path, sizeof(path), "%s/blackbox_ring.mmap", dir_path);
    const size_t total = kBlackBoxSlotCount * (sizeof(BlackBoxHeader) + kBlackBoxSlotBytes);
    return ring_arena_.map_file_rw(path, total);
}

KortexStatus BlackBoxRecorder::write_slot(uint32_t slot, const void* payload, size_t bytes) noexcept {
    if (!ring_arena_.valid() || slot >= kBlackBoxSlotCount || payload == nullptr || bytes > kBlackBoxSlotBytes) {
        return KORTEX_ERR_INVALID_ARG;
    }
    const size_t stride = sizeof(BlackBoxHeader) + kBlackBoxSlotBytes;
    uint8_t* base = ring_arena_.data() + (slot * stride);
    BlackBoxHeader header{};
    header.magic = kBlackBoxMagic;
    header.slot_index = slot;
    header.payload_bytes = static_cast<uint32_t>(bytes);
    header.fnv1a_checksum = fnv1a_32(static_cast<const uint8_t*>(payload), bytes);
    header.timestamp_ns = static_cast<uint64_t>(
        std::chrono::duration_cast<std::chrono::nanoseconds>(
            std::chrono::system_clock::now().time_since_epoch()
        ).count()
    );
    std::memcpy(base, &header, sizeof(header));
    std::memcpy(base + sizeof(header), payload, bytes);
    (void)msync(base, sizeof(header) + bytes, MS_SYNC);
    return KORTEX_OK;
}

KortexStatus BlackBoxRecorder::read_slot(
    uint32_t slot,
    void* out_payload,
    size_t cap,
    size_t* out_bytes
) const noexcept {
    if (!ring_arena_.valid() || slot >= kBlackBoxSlotCount || out_payload == nullptr || out_bytes == nullptr) {
        return KORTEX_ERR_INVALID_ARG;
    }
    const size_t stride = sizeof(BlackBoxHeader) + kBlackBoxSlotBytes;
    const uint8_t* base = ring_arena_.data() + (slot * stride);
    BlackBoxHeader header{};
    std::memcpy(&header, base, sizeof(header));
    if (header.magic != kBlackBoxMagic || header.payload_bytes > cap || header.payload_bytes > kBlackBoxSlotBytes) {
        return KORTEX_ERR_BLACKBOX_CORRUPT;
    }
    const uint8_t* src = base + sizeof(header);
    if (fnv1a_32(src, header.payload_bytes) != header.fnv1a_checksum) {
        return KORTEX_ERR_BLACKBOX_CORRUPT;
    }
    std::memcpy(out_payload, src, header.payload_bytes);
    *out_bytes = header.payload_bytes;
    return KORTEX_OK;
}

KortexStatus RagVault::open(const char* index_path, const char* gotcha_path) noexcept {
    const KortexStatus s1 = index_arena_.map_file_rw(index_path, 1024U * 1024U);
    if (s1 != KORTEX_OK) {
        return s1;
    }
    return gotcha_arena_.map_file_rw(gotcha_path, 256U * sizeof(GotchaRecord));
}

}  // namespace kortex
