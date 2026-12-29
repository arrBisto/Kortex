#ifndef KORTEX_C_ABI_H
#define KORTEX_C_ABI_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef enum KortexStatus {
    KORTEX_OK = 0,
    KORTEX_ERR_INVALID_ARG = -1,
    KORTEX_ERR_PARSE = -2,
    KORTEX_ERR_UNPROVEN_BOUNDS = -3,
    KORTEX_ERR_ALIAS_VIOLATION = -4,
    KORTEX_ERR_UNIT_MISMATCH = -5,
    KORTEX_ERR_DIV_BY_ZERO = -6,
    KORTEX_ERR_ALIGN_FAULT = -7,
    KORTEX_ERR_MMAP_FAILED = -8,
    KORTEX_ERR_MEMFD_FAILED = -9,
    KORTEX_ERR_CACHE_MISS = -10,
    KORTEX_ERR_VAULT_LOCKED = -11,
    KORTEX_ERR_BLACKBOX_CORRUPT = -12
} KortexStatus;

typedef enum IridiumOpcode {
    IR_OP_NOP = 0x00,
    IR_OP_VLOAD = 0x01,
    IR_OP_VSTORE = 0x02,
    IR_OP_LOAD = 0x03,
    IR_OP_STORE = 0x04,
    IR_OP_P0_LD = 0x05,
    IR_OP_P0_ST = 0x06,
    IR_OP_BFX = 0x07,
    IR_OP_BFI = 0x08,
    IR_OP_PREFETCH = 0x09,
    IR_OP_VADD = 0x10,
    IR_OP_VSUB = 0x11,
    IR_OP_VMUL = 0x12,
    IR_OP_VDIV = 0x13,
    IR_OP_VFMA = 0x14,
    IR_OP_VDIV_FAST = 0x15,
    IR_OP_VRSQRT_FAST = 0x16,
    IR_OP_VSPLAT = 0x17,
    IR_OP_VMIN = 0x18,
    IR_OP_VMAX = 0x19,
    IR_OP_VDOT = 0x1A,
    IR_OP_VHSUM = 0x1B,
    IR_OP_ADD = 0x20,
    IR_OP_SUB = 0x21,
    IR_OP_MUL = 0x22,
    IR_OP_SHL = 0x23,
    IR_OP_SHR = 0x24,
    IR_OP_AND = 0x25,
    IR_OP_OR = 0x26,
    IR_OP_XOR = 0x27,
    IR_OP_SEL = 0x30,
    IR_OP_CMP_LT = 0x31,
    IR_OP_CMP_EQ = 0x32,
    IR_OP_LOOP_BEGIN = 0x33,
    IR_OP_LOOP_END = 0x34,
    IR_OP_CALL_IR = 0x40,
    IR_OP_CALL_HOST = 0x41,
    IR_OP_RET = 0x4F
} IridiumOpcode;

typedef enum IridiumTypeTag {
    IR_T_NONE = 0x00,
    IR_T_F32 = 0x01,
    IR_T_F64 = 0x02,
    IR_T_I32 = 0x03,
    IR_T_U32 = 0x04,
    IR_T_BOOL = 0x05,
    IR_T_V4F32 = 0x11,
    IR_T_V2F64 = 0x12,
    IR_T_V4I32 = 0x13,
    IR_T_V8F16 = 0x14,
    IR_T_V16U8 = 0x15,
    IR_T_PTR_F32 = 0x21,
    IR_T_PTR_F64 = 0x22,
    IR_T_PTR_U32 = 0x23
} IridiumTypeTag;

#pragma pack(push, 1)
typedef struct KortexSsaInst {
    uint8_t opcode;
    uint8_t dst_reg;
    uint8_t src1_reg;
    uint8_t src2_reg;
    uint8_t src3_reg;
    uint8_t type_tag;
    uint16_t imm16;
    uint32_t aux32;
} KortexSsaInst;

typedef struct KortexCodeHash256 {
    uint8_t bytes[32];
} KortexCodeHash256;

typedef struct KortexCompileStats {
    uint32_t inst_count;
    uint32_t code_bytes;
    uint32_t cache_hit;
    uint32_t compile_micros;
    uint32_t proved_bounds;
    uint32_t alias_mask;
    KortexCodeHash256 simhash;
} KortexCompileStats;
#pragma pack(pop)

#ifdef __cplusplus
static_assert(sizeof(KortexSsaInst) == 16, "KortexSsaInst must be exactly 16 bytes");
static_assert(sizeof(KortexCodeHash256) == 32, "KortexCodeHash256 must be 32 bytes");
#endif

typedef struct KortexEngineHandle KortexEngineHandle;

typedef int32_t (*KortexHostCallbackFn)(uint32_t sym_id, void* page0_base, void* user_ctx);

KortexEngineHandle* kortex_engine_create(const char* cache_dir, size_t page0_bytes);
void kortex_engine_destroy(KortexEngineHandle* engine);

int32_t kortex_iridium_compile_irx(
    KortexEngineHandle* engine,
    const KortexSsaInst* insts,
    size_t inst_count,
    uint32_t* out_arm64_words,
    size_t out_word_cap,
    size_t* out_word_count,
    KortexCompileStats* out_stats
);

int32_t kortex_iridium_exec_memfd(
    const uint32_t* arm64_words,
    size_t word_count,
    void* page0_base,
    float* x_buf,
    float* y_buf,
    size_t lane_count
);

void kortex_simhash256_compute(
    const KortexSsaInst* insts,
    size_t inst_count,
    KortexCodeHash256* out_hash
);

uint32_t kortex_simhash256_hamming(
    const KortexCodeHash256* a,
    const KortexCodeHash256* b
);

int32_t kortex_blackbox_snapshot(
    KortexEngineHandle* engine,
    uint32_t slot_index,
    const void* payload,
    size_t payload_bytes
);

int32_t kortex_blackbox_restore(
    KortexEngineHandle* engine,
    uint32_t slot_index,
    void* out_payload,
    size_t out_cap,
    size_t* out_bytes
);

#ifdef __cplusplus
}
#endif

#endif
