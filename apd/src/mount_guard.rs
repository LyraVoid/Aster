//! Durable record of the module-mount step a boot performed.
//!
//! A bad injection can break path resolution before the boot reaches
//! `boot-completed`, leaving no trace for the next boot. The step is written
//! down before it runs and removed once it is known to have finished.

use std::io::Write as _;
use std::path::Path;

use anyhow::{Context, Result};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Inflight {
    pub boot_id: String,
    pub generation: u64,
    pub provider: String,
    pub detail: String,
}

impl Inflight {
    #[must_use]
    pub fn describe(&self) -> String {
        let detail = if self.detail.is_empty() {
            String::new()
        } else {
            format!(" ({})", self.detail)
        };
        format!(
            "{} mount{} in boot {} generation {}",
            self.provider, detail, self.boot_id, self.generation
        )
    }
}

pub fn begin(
    path: &Path,
    provider: &str,
    detail: &str,
    boot_id: &str,
    generation: u64,
) -> Result<()> {
    if let Some(parent) = path.parent() {
        std::fs::create_dir_all(parent).with_context(|| format!("create {}", parent.display()))?;
    }
    let stamp = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map_or(0, |since| since.as_secs());
    let mut file =
        std::fs::File::create(path).with_context(|| format!("create {}", path.display()))?;
    file.write_all(
        format!(
            "boot_id={boot_id}\ngeneration={generation}\nprovider={}\ndetail={}\ntime={stamp}\n",
            sanitize(provider),
            sanitize(detail),
        )
        .as_bytes(),
    )
    .with_context(|| format!("write {}", path.display()))?;
    file.sync_all()
        .with_context(|| format!("sync {}", path.display()))
}

#[must_use]
pub fn read(path: &Path) -> Option<Inflight> {
    let content = std::fs::read_to_string(path).ok()?;
    let mut boot_id = None;
    let mut generation = None;
    let mut provider = None;
    let mut detail = None;
    for line in content.lines() {
        let Some((key, value)) = line.split_once('=') else {
            continue;
        };
        match key {
            "boot_id" => boot_id = Some(value.to_string()),
            "generation" => generation = value.parse().ok(),
            "provider" => provider = Some(value.to_string()),
            "detail" => detail = Some(value.to_string()),
            _ => {}
        }
    }
    Some(Inflight {
        boot_id: boot_id?,
        generation: generation.unwrap_or(0),
        provider: provider?,
        detail: detail.unwrap_or_default(),
    })
}

/// True when the record belongs to an earlier userspace cycle: that step never
/// finished, so repeating it has to be a deliberate choice.
#[must_use]
pub fn died(path: &Path) -> bool {
    let Ok(epoch) = crate::startup_epoch::current_or_create() else {
        return false;
    };
    read(path).is_some_and(|record| {
        record.boot_id != epoch.boot_id
            || (record.generation != 0 && record.generation != epoch.generation)
    })
}

pub fn try_clear(path: &Path) -> Result<()> {
    match std::fs::remove_file(path) {
        Ok(()) => Ok(()),
        Err(error) if error.kind() == std::io::ErrorKind::NotFound => Ok(()),
        Err(error) => Err(error).with_context(|| format!("could not clear {}", path.display())),
    }
}

/// Drop the record only when it belongs to this userspace cycle. A stale
/// record must survive: it is what tells the next boot not to repeat a step
/// that stopped an earlier one.
pub fn clear_if_ours(path: &Path) -> Result<()> {
    let epoch = crate::startup_epoch::current_or_create()?;
    let ours = read(path).is_none_or(|record| {
        record.boot_id == epoch.boot_id
            && (record.generation == 0 || record.generation == epoch.generation)
    });
    if ours {
        try_clear(path)?;
    }
    Ok(())
}

fn sanitize(value: &str) -> String {
    value.replace(['\n', '\r'], " ")
}

pub fn append_log(path: &Path, block: &str, max_bytes: u64) -> Result<()> {
    if let Some(parent) = path.parent() {
        std::fs::create_dir_all(parent).with_context(|| format!("create {}", parent.display()))?;
    }
    let size = std::fs::metadata(path).map_or(0, |meta| meta.len());
    if size > 0 && size.saturating_add(block.len() as u64) > max_bytes {
        let rotated = path.with_extension("old");
        let _ = std::fs::remove_file(&rotated);
        std::fs::rename(path, &rotated)
            .with_context(|| format!("rotate {} to {}", path.display(), rotated.display()))?;
    }
    let mut file = std::fs::OpenOptions::new()
        .create(true)
        .append(true)
        .open(path)
        .with_context(|| format!("open {}", path.display()))?;
    file.write_all(block.as_bytes())
        .with_context(|| format!("append {}", path.display()))?;
    let _ = file.sync_all();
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
                "aster-guard-{}-{}",
                std::process::id(),
                NEXT_DIR.fetch_add(1, Ordering::Relaxed)
            ));
            std::fs::create_dir(&path).unwrap();
            Self(path)
        }
    }

    impl Drop for TempDir {
        fn drop(&mut self) {
            let _ = std::fs::remove_dir_all(&self.0);
        }
    }

    #[test]
    fn record_round_trips_and_is_cleared() {
        let dir = TempDir::new();
        let path = dir.0.join("mount_inflight");
        begin(&path, "builtin", "mode=auto", "boot-a", 1).unwrap();
        let record = read(&path).unwrap();
        assert_eq!(record.boot_id, "boot-a");
        assert_eq!(record.generation, 1);
        assert_eq!(record.provider, "builtin");
        try_clear(&path).unwrap();
        assert!(read(&path).is_none());
    }

    #[test]
    fn log_rotates_after_the_limit() {
        let dir = TempDir::new();
        let path = dir.0.join("mount.log");
        append_log(&path, "first\n", 8).unwrap();
        append_log(&path, "second\n", 8).unwrap();
        assert!(path.with_extension("old").is_file());
        assert_eq!(std::fs::read_to_string(&path).unwrap(), "second\n");
    }

    #[test]
    fn newlines_in_fields_cannot_break_the_format() {
        let dir = TempDir::new();
        let path = dir.0.join("mount_inflight");
        begin(&path, "builtin", "line1\nline2", "boot-a", 2).unwrap();
        let record = read(&path).unwrap();
        assert_eq!(record.detail, "line1 line2");
    }
}
