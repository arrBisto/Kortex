#ifndef KORTEX_ARBITER_HPP
#define KORTEX_ARBITER_HPP

#include <atomic>
#include <cstdint>

namespace kortex {

enum class KortexMode : uint8_t {
    kIdle = 0,
    kInteractiveVoice = 1,
    kDeepForge = 2,
    kGameSandbox = 3,
    kReverseLab = 4
};

class RamArbiter {
public:
    RamArbiter() noexcept = default;

    bool try_acquire(uint64_t required_bytes, KortexMode mode) noexcept {
        uint64_t current = active_bytes_.load(std::memory_order_relaxed);
        if (current + required_bytes > budget_bytes_) {
            return false;
        }
        active_bytes_.fetch_add(required_bytes, std::memory_order_release);
        active_mode_.store(static_cast<uint8_t>(mode), std::memory_order_release);
        return true;
    }

    void release(uint64_t released_bytes) noexcept {
        uint64_t current = active_bytes_.load(std::memory_order_relaxed);
        if (released_bytes >= current) {
            active_bytes_.store(0, std::memory_order_release);
            active_mode_.store(static_cast<uint8_t>(KortexMode::kIdle), std::memory_order_release);
        } else {
            active_bytes_.fetch_sub(released_bytes, std::memory_order_release);
        }
    }

    bool should_disable_ui_blur() const noexcept {
        return active_bytes_.load(std::memory_order_acquire) > 0;
    }

    uint64_t active_bytes() const noexcept {
        return active_bytes_.load(std::memory_order_acquire);
    }

    void set_budget(uint64_t bytes) noexcept { budget_bytes_ = bytes; }

private:
    uint64_t budget_bytes_ = 8ULL * 1024ULL * 1024ULL * 1024ULL;
    std::atomic<uint64_t> active_bytes_{0};
    std::atomic<uint8_t> active_mode_{static_cast<uint8_t>(KortexMode::kIdle)};
};

}  // namespace kortex

#endif
