mod apd;
mod assets;
mod avc_policy;
mod cli;
mod defs;
mod event;
mod folk_mount;
mod folk_mount_plan;
mod insmod;
mod late_load;
mod lua;
mod magica;
mod metamodule;
mod module;
mod module_config;
mod module_icon;
mod module_layout;
mod mount_guard;
mod package;
#[cfg(any(target_os = "linux", target_os = "android"))]
mod pty;
mod resetprop;
mod restorecon;
mod runtime_safety;
mod sepolicy;
mod startup_epoch;
mod supercall;
mod utils;
fn main() -> anyhow::Result<()> {
    cli::run()
}
