//! Read-only boot probe.
//!
//! Records what the boot-stage process actually observed, so a boot event can be
//! confirmed without opening the manager and without changing any state. The
//! only write is one appended line in the probe log; every other value is read
//! from `/proc` and `/sys`. It never opens the runtime-safety store lock, so it
//! can never block or disturb a running session.

use super::platform;
use anyhow::Result;
use serde_json::{Value, json};
use std::{
    fs,
    path::{Path, PathBuf},
};

/// Where the magic-mount modules live, used to count module-backed mounts
/// without following or touching them.
const MODULES: &str = crate::defs::MODULE_DIR;

fn read(path: impl AsRef<Path>) -> Option<String> {
    fs::read_to_string(path)
        .ok()
        .map(|value| value.trim().to_owned())
}

fn link(path: impl AsRef<Path>) -> Option<String> {
    fs::read_link(path)
        .ok()
        .map(|value| value.to_string_lossy().into_owned())
}

/// Number of modules that would be considered enabled for this boot.
fn module_count() -> usize {
    fs::read_dir(MODULES)
        .map(|entries| {
            entries
                .flatten()
                .filter(|entry| entry.path().is_dir())
                .filter(|entry| !entry.path().join(crate::defs::DISABLE_FILE_NAME).exists())
                .count()
        })
        .unwrap_or(0)
}

/// Mounts whose source lives under the module directory. This is the observation
/// that distinguishes "magic mount ran" from "magic mount was skipped".
fn module_mounts() -> usize {
    read("/proc/self/mountinfo")
        .map(|info| {
            info.lines()
                .filter(|line| line.split(' ').any(|field| field.starts_with(MODULES)))
                .count()
        })
        .unwrap_or(0)
}

fn safemode() -> Value {
    let props: Vec<Value> = ["persist.sys.safemode", "ro.sys.safemode"]
        .into_iter()
        .map(|key| json!({"key": key, "value": crate::utils::getprop(key)}))
        .collect();
    // Raw kernel answer, unvalidated: the probe reports, it does not decide.
    let kernel = crate::supercall::sc_su_get_safemode(c"su");
    json!({"properties": props, "kernel_supercall": kernel})
}

/// Which kernel patch answers the supercall interface, asked with the same key
/// and version code the runtime uses. This distinguishes "the event fired" from
/// "the event fired and the pinned KernelPatch ABI still answers".
fn kernelpatch() -> Value {
    let key = c"su";
    let hello = crate::supercall::sc_hello(key);
    let version = crate::supercall::sc_kernelpatch_version(key);
    let mut build_time = [0u8; 64];
    let build = crate::supercall::sc_build_time(key, &mut build_time);
    let text = |bytes: &[u8]| {
        let end = bytes
            .iter()
            .position(|byte| *byte == 0)
            .unwrap_or(bytes.len());
        String::from_utf8_lossy(&bytes[..end]).trim().to_owned()
    };
    json!({
        "hello_raw": hello,
        "hello_ok": hello == crate::supercall::SUPERCALL_HELLO_MAGIC,
        "version_raw": version,
        "version": crate::supercall::version_string(version),
        "build_time_raw": build,
        "build_time": text(&build_time),
        "expected_version": crate::supercall::expected_version(),
    })
}

fn adb() -> Value {
    let props: Vec<Value> = ["service.adb.root", "service.adb.tcp.port"]
        .into_iter()
        .map(|key| json!({"key": key, "value": crate::utils::getprop(key)}))
        .collect();
    json!({"properties": props})
}

/// Build one single-line JSON record for `stage` on `boot`.
pub fn record(stage: &str, boot: &str) -> Result<String> {
    let self_ns = link("/proc/self/ns/mnt");
    let init_ns = link("/proc/1/ns/mnt");
    let report = json!({
        "uptime": platform::uptime()?,
        "stage": stage,
        "boot_id": boot,
        "pid": std::process::id(),
        "ppid": std::os::unix::process::parent_id(),
        "euid": unsafe { libc::geteuid() },
        "egid": unsafe { libc::getegid() },
        "session_id": unsafe { libc::getsid(0) },
        "cgroups": read("/proc/self/cgroup"),
        "selinux_context": read("/proc/self/attr/current"),
        "selinux_enforce": read("/sys/fs/selinux/enforce"),
        "init_context": read("/proc/1/attr/current"),
        "mnt_ns_self": self_ns,
        "mnt_ns_init": init_ns,
        "mnt_ns_matches_init": self_ns.is_some() && self_ns == init_ns,
        "jailbreak_mode": PathBuf::from(crate::defs::ADB_DIR).join("jailbreak").exists(),
        "kernelpatch_module": Path::new("/sys/module/kernelpatch").exists(),
        "kernelpatch_version": read("/sys/module/kernelpatch/version"),
        "kernelpatch": kernelpatch(),
        "magic_mount_enabled": Path::new(crate::defs::MAGIC_MOUNT_FILE).exists(),
        "folk_mount_mode": crate::folk_mount::read_mount_mode()
            .ok()
            .map(|mode| mode.as_str()),
        "folk_mount_next_provider": crate::folk_mount::resolve_provider()
            .ok()
            .map(|provider| provider.as_str()),
        "folk_mount_boot_provider": crate::folk_mount::boot_provider(),
        "modules_enabled": module_count(),
        "module_mounts": module_mounts(),
        "safemode": safemode(),
        "adb": adb(),
        "safety_dir": super::ROOT,
    });
    Ok(serde_json::to_string(&report)?)
}
