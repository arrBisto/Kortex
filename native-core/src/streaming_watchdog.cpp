#include "kortex/watchdog.hpp"
#include <cstring>

namespace kortex {

StreamingVerifier::StreamingVerifier() noexcept {
    reset();
}

void StreamingVerifier::reset() noexcept {
    std::memset(stack_, 0, sizeof(stack_));
    std::memset(reg_types_, 0, sizeof(reg_types_));
    depth_ = 0;
    last_stmt_token_pos_ = 0;
    rollback_pending_ = false;
}

void StreamingVerifier::bind_register(uint8_t reg_idx, uint8_t type_tag) noexcept {
    if (reg_idx < kMaxRegisters) {
        reg_types_[reg_idx] = type_tag;
    }
}

bool StreamingVerifier::is_token_type_allowed(uint8_t candidate_type_tag) const noexcept {
    if (depth_ == 0) {
        return true;
    }
    const SamplerFrame& top = stack_[depth_ - 1];
    if (top.required_sigil == IR_T_NONE) {
        return true;
    }
    return candidate_type_tag == top.required_sigil;
}

bool StreamingVerifier::accept_opcode(uint8_t opcode, uint8_t arity, uint8_t required_sigil) noexcept {
    if (depth_ >= 64) {
        rollback_pending_ = true;
        return false;
    }
    if (arity == 0) {
        return true;
    }
    stack_[depth_].active_opcode = opcode;
    stack_[depth_].expected_arity = arity;
    stack_[depth_].filled_args = 0;
    stack_[depth_].required_sigil = required_sigil;
    depth_ += 1;
    return true;
}

bool StreamingVerifier::accept_operand(uint8_t reg_idx, uint8_t type_tag) noexcept {
    if (reg_idx >= kMaxRegisters || !is_token_type_allowed(type_tag)) {
        rollback_pending_ = true;
        return false;
    }
    if (depth_ == 0) {
        return true;
    }
    SamplerFrame& top = stack_[depth_ - 1];
    top.filled_args += 1;
    if (top.filled_args >= top.expected_arity) {
        depth_ -= 1;
    }
    return true;
}

void StreamingVerifier::mark_stmt_boundary(uint32_t token_pos) noexcept {
    last_stmt_token_pos_ = token_pos;
}

}  // namespace kortex
