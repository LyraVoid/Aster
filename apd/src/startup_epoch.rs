//! Android userspace startup epochs.
//!
//! One kernel boot can contain several userspace starts: a soft reboot re-runs
//! the boot stages without changing the kernel boot id. A startup step that
//! must run once per cycle therefore keys on `(boot_id, generation)`.

use std::fs::{self, File, OpenOptions};
use std::os::fd::AsRawFd;
use std::os::unix::fs::OpenOptionsExt;
use std::path::Path;

use anyhow::{Context, Result, bail};
use const_format::concatcp;
use serde::{Deserialize, Serialize};

use crate::defs;

const STATE: &str = concatcp!(defs::WORKING_DIR, "startup_epoch.json");
const LOCK: &str = concatcp!(defs::WORKING_DIR, "startup_epoch.lock");

#[derive(Clone, Debug, Default, Deserialize, PartialEq, Eq, Serialize)]
#[serde(deny_unknown_fields)]
pub struct StartupEpoch {
    pub boot_id: String,
    pub generation: u64,
}

fn current_boot_id() -> Result<String> {
    fs::read_to_string("/proc/sys/kernel/random/boot_id")
        .context("Read kernel boot id")
        .map(|value| value.trim().to_owned())
}

fn read(path: &Path) -> Result<Option<StartupEpoch>> {
    match fs::read(path) {
        Ok(bytes) => serde_json::from_slice(&bytes)
            .context("Invalid Android userspace startup epoch")
            .map(Some),
        Err(error) if error.kind() == std::io::ErrorKind::NotFound => Ok(None),
        Err(error) => Err(error).context("Read Android userspace startup epoch"),
    }
}

fn write(path: &Path, epoch: &StartupEpoch) -> Result<()> {
    let mut body = serde_json::to_vec(epoch)?;
    body.push(b'\n');
    crate::utils::write_atomic(path, &body)
}

fn lock(path: &Path) -> Result<File> {
    if let Some(parent) = path.parent() {
        fs::create_dir_all(parent)?;
    }
    let file = OpenOptions::new()
        .read(true)
        .write(true)
        .create(true)
        .truncate(false)
        .mode(0o600)
        .custom_flags(libc::O_CLOEXEC | libc::O_NOFOLLOW)
        .open(path)
        .with_context(|| format!("open {}", path.display()))?;
    // SAFETY: the descriptor stays owned by `file` until the guard is dropped.
    if unsafe { libc::flock(file.as_raw_fd(), libc::LOCK_EX) } != 0 {
        return Err(std::io::Error::last_os_error())
            .context("Lock Android userspace startup epoch");
    }
    Ok(file)
}

fn next_generation(current: u64) -> Result<u64> {
    current
        .checked_add(1)
        .context("Android userspace startup generation overflow")
}

fn current_or_create_at(state: &Path, lock_path: &Path, boot_id: &str) -> Result<StartupEpoch> {
    let _lock = lock(lock_path)?;
    let epoch = match read(state)? {
        Some(epoch) if epoch.boot_id == boot_id && epoch.generation > 0 => epoch,
        Some(epoch) => StartupEpoch {
            boot_id: boot_id.to_owned(),
            generation: next_generation(epoch.generation)?,
        },
        None => StartupEpoch {
            boot_id: boot_id.to_owned(),
            generation: 1,
        },
    };
    if read(state)?.as_ref() != Some(&epoch) {
        write(state, &epoch)?;
    }
    Ok(epoch)
}

fn advance_at(state: &Path, lock_path: &Path, boot_id: &str) -> Result<StartupEpoch> {
    let _lock = lock(lock_path)?;
    let previous = read(state)?.unwrap_or_else(|| StartupEpoch {
        boot_id: boot_id.to_owned(),
        generation: 0,
    });
    let epoch = StartupEpoch {
        boot_id: boot_id.to_owned(),
        generation: next_generation(previous.generation)?,
    };
    write(state, &epoch)?;
    Ok(epoch)
}

pub fn current_or_create() -> Result<StartupEpoch> {
    let boot_id = current_boot_id()?;
    bail_if_empty(&boot_id)?;
    current_or_create_at(Path::new(STATE), Path::new(LOCK), &boot_id)
}

pub fn advance_soft_reboot() -> Result<StartupEpoch> {
    let boot_id = current_boot_id()?;
    bail_if_empty(&boot_id)?;
    advance_at(Path::new(STATE), Path::new(LOCK), &boot_id)
}

fn bail_if_empty(boot_id: &str) -> Result<()> {
    if boot_id.is_empty() {
        bail!("Kernel boot id is empty");
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::sync::atomic::{AtomicUsize, Ordering};

    static NEXT_DIR: AtomicUsize = AtomicUsize::new(0);

    struct TempDir(std::path::PathBuf);

    impl TempDir {
        fn new() -> Self {
            let path = std::env::temp_dir().join(format!(
                "aster-epoch-{}-{}",
                std::process::id(),
                NEXT_DIR.fetch_add(1, Ordering::Relaxed)
            ));
            fs::create_dir(&path).unwrap();
            Self(path)
        }
    }

    impl Drop for TempDir {
        fn drop(&mut self) {
            let _ = fs::remove_dir_all(&self.0);
        }
    }

    fn state_paths(dir: &TempDir) -> (std::path::PathBuf, std::path::PathBuf) {
        (dir.0.join("epoch.json"), dir.0.join("epoch.lock"))
    }

    #[test]
    fn cold_boots_and_soft_reboots_get_distinct_generations() -> Result<()> {
        let dir = TempDir::new();
        let (state, lock_path) = state_paths(&dir);
        let first = current_or_create_at(&state, &lock_path, "boot-a")?;
        assert_eq!(first.generation, 1);
        assert_eq!(current_or_create_at(&state, &lock_path, "boot-a")?, first);
        let soft = advance_at(&state, &lock_path, "boot-a")?;
        assert_eq!(soft.generation, 2);
        assert_eq!(soft.boot_id, "boot-a");
        let cold = current_or_create_at(&state, &lock_path, "boot-b")?;
        assert_eq!(cold.generation, 3);
        assert_eq!(cold.boot_id, "boot-b");
        Ok(())
    }

    #[test]
    fn malformed_epoch_is_not_silently_reset() -> Result<()> {
        let dir = TempDir::new();
        let (state, lock_path) = state_paths(&dir);
        fs::write(&state, "broken")?;
        assert!(current_or_create_at(&state, &lock_path, "boot-a").is_err());
        assert_eq!(fs::read_to_string(state)?, "broken");
        Ok(())
    }
}
