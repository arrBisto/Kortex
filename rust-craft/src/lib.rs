use core::slice;

#[repr(C)]
pub struct CraftProbeReport {
    pub detected_format: u32,
    pub total_bytes: u64,
    pub entropy_q8: u32,
    pub header_valid: u32,
}

const FMT_UNKNOWN: u32 = 0;
const FMT_ELF: u32 = 1;
const FMT_GGUF: u32 = 2;
const FMT_WASM: u32 = 3;
const FMT_APK_ZIP: u32 = 4;
const FMT_IRX: u32 = 5;

fn detect_magic(data: &[u8]) -> u32 {
    if data.len() < 4 {
        return FMT_UNKNOWN;
    }
    match &data[0..4] {
        [0x7F, b'E', b'L', b'F'] => FMT_ELF,
        b"GGUF" => FMT_GGUF,
        [0x00, b'a', b's', b'm'] => FMT_WASM,
        [0x50, 0x4B, 0x03, 0x04] => FMT_APK_ZIP,
        b"IRX1" => FMT_IRX,
        _ => FMT_UNKNOWN,
    }
}

#[no_mangle]
pub extern "C" fn craft_probe_buffer(
    ptr: *const u8,
    len: usize,
    out_report: *mut CraftProbeReport,
) -> i32 {
    if ptr.is_null() || out_report.is_null() {
        return -1;
    }
    let bytes = unsafe { slice::from_raw_parts(ptr, len) };
    let fmt = detect_magic(bytes);
    let mut hist = [0u32; 256];
    let sample_len = bytes.len().min(4096);
    for &b in &bytes[..sample_len] {
        hist[b as usize] += 1;
    }
    let mut entropy = 0.0f64;
    if sample_len > 0 {
        let denom = sample_len as f64;
        for &count in &hist {
            if count > 0 {
                let p = (count as f64) / denom;
                entropy -= p * p.log2();
            }
        }
    }
    unsafe {
        *out_report = CraftProbeReport {
            detected_format: fmt,
            total_bytes: len as u64,
            entropy_q8: (entropy * 256.0) as u32,
            header_valid: if fmt != FMT_UNKNOWN { 1 } else { 0 },
        };
    }
    0
}
