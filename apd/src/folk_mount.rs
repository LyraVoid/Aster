//! Folk Mount: built-in module mounting.
//!
//! `mount_plan` decides what to mount; this module supplies the Android
//! filesystem and mount primitives, selects a provider, and records what each
//! boot did.

use std::fmt::Write as _;
use std::fs;
use std::path::{Path, PathBuf};

use anyhow::{Context, Result, bail};
use log::{info, warn};
use rustix::fs::{FlockOperation, Gid, MetadataExt, Mode, Uid, chmod, chown, flock};
use rustix::mount::{
    MountFlags, MountPropagationFlags, UnmountFlags, mount, mount_bind, mount_change, mount_move,
    unmount,
};
use serde_json::json;

use crate::defs;
use crate::folk_mount_plan::{self, FileMeta, MountOps, Node, NodeFileType, RealDirEntry};
use crate::mount_guard;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MountMode {
    Auto,
    Builtin,
    Metamodule,
    /// Inject nothing; modules stay inert until a provider is chosen.
    Off,
}

impl MountMode {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Auto => "auto",
            Self::Builtin => "builtin",
            Self::Metamodule => "metamodule",
            Self::Off => "off",
        }
    }

    #[must_use]
    pub fn parse(value: &str) -> Option<Self> {
        match value.trim() {
            "auto" => Some(Self::Auto),
            "builtin" => Some(Self::Builtin),
            "metamodule" => Some(Self::Metamodule),
            "off" => Some(Self::Off),
            _ => None,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Provider {
    Builtin,
    Metamodule,
    /// No provider runs this boot.
    None,
}

impl Provider {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Builtin => "builtin",
            Self::Metamodule => "metamodule",
            Self::None => "none",
        }
    }
}

#[derive(Debug, Clone)]
pub struct MountOutcome {
    pub provider: Provider,
    pub target_count: usize,
    pub skipped_count: usize,
    /// True when rollback or staging cleanup could not undo every mount.
    pub partial: bool,
    pub residue: Vec<PathBuf>,
    /// True when the provider ran but published nothing.
    pub noop: bool,
}

impl MountOutcome {
    #[must_use]
    pub const fn empty(provider: Provider) -> Self {
        Self {
            provider,
            target_count: 0,
            skipped_count: 0,
            partial: false,
            residue: Vec::new(),
            noop: true,
        }
    }

    fn failed(provider: Provider) -> Self {
        Self {
            noop: false,
            ..Self::empty(provider)
        }
    }
}

#[derive(Debug)]
struct MountFailure {
    outcome: MountOutcome,
    source: anyhow::Error,
}

impl std::fmt::Display for MountFailure {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        write!(f, "{:#}", self.source)
    }
}

impl std::error::Error for MountFailure {
    fn source(&self) -> Option<&(dyn std::error::Error + 'static)> {
        Some(self.source.root_cause())
    }
}

#[derive(Debug, Clone, Default)]
struct RuntimeRecord {
    boot_id: String,
    generation: u64,
    provider: Option<String>,
    result: String,
    target_count: Option<usize>,
    error: Option<String>,
}

pub fn read_mount_mode() -> Result<MountMode> {
    read_mount_mode_at(Path::new(defs::FOLK_MOUNT_CONFIG))
}

fn read_mount_mode_at(path: &Path) -> Result<MountMode> {
    match fs::read_to_string(path) {
        Ok(content) => Ok(MountMode::parse(&content).unwrap_or_else(|| {
            warn!(
                "invalid mount mode {:?} in {}, falling back to auto",
                content.trim(),
                path.display()
            );
            MountMode::Auto
        })),
        Err(e) if e.kind() == std::io::ErrorKind::NotFound => {
            // The legacy marker was an explicit opt-in; everything else starts
            // on the built-in engine unless a metamodule is enabled.
            let mode = if Path::new(defs::MAGIC_MOUNT_FILE).exists() {
                MountMode::Builtin
            } else {
                MountMode::Auto
            };
            if let Err(e) = write_mount_mode_at(path, mode) {
                warn!("folk mount: could not persist the default mode: {e:#}");
            }
            Ok(mode)
        }
        Err(e) => Err(e).with_context(|| format!("failed to read {}", path.display())),
    }
}

pub fn write_mount_mode(mode: MountMode) -> Result<()> {
    write_mount_mode_at(Path::new(defs::FOLK_MOUNT_CONFIG), mode)
}

fn write_mount_mode_at(path: &Path, mode: MountMode) -> Result<()> {
    crate::utils::write_atomic(path, format!("{}\n", mode.as_str()).as_bytes())
}

fn metamodule_state() -> (Option<String>, bool) {
    let Some(path) = crate::metamodule::get_metamodule_path() else {
        return (None, false);
    };
    let enabled =
        !path.join(defs::DISABLE_FILE_NAME).exists() && !path.join(defs::REMOVE_FILE_NAME).exists();
    let id = path
        .file_name()
        .and_then(|name| name.to_str())
        .map(ToString::to_string);
    (id, enabled)
}

const fn provider_for(mode: MountMode, metamodule_enabled: bool) -> Provider {
    match mode {
        MountMode::Off => Provider::None,
        MountMode::Metamodule => Provider::Metamodule,
        MountMode::Auto if metamodule_enabled => Provider::Metamodule,
        MountMode::Builtin | MountMode::Auto => Provider::Builtin,
    }
}

pub fn resolve_provider() -> Result<Provider> {
    let mode = read_mount_mode()?;
    let (_, metamodule_enabled) = metamodule_state();
    Ok(provider_for(mode, metamodule_enabled))
}

fn current_boot_id() -> Option<String> {
    fs::read_to_string("/proc/sys/kernel/random/boot_id")
        .ok()
        .map(|value| value.trim().to_string())
}

fn sanitize(value: &str) -> String {
    value.replace(['\n', '\r'], " ")
}

fn write_runtime(record: &RuntimeRecord) -> Result<()> {
    let contents = format!(
        "boot_id={}\ngeneration={}\nprovider={}\nresult={}\ntarget_count={}\nerror={}\n",
        record.boot_id,
        record.generation,
        record.provider.as_deref().unwrap_or(""),
        record.result,
        record
            .target_count
            .map_or_else(String::new, |count| count.to_string()),
        record.error.as_deref().map_or_else(String::new, sanitize),
    );
    crate::utils::write_atomic(Path::new(defs::FOLK_MOUNT_RUNTIME), contents.as_bytes())
}

fn read_runtime() -> Option<RuntimeRecord> {
    let content = fs::read_to_string(defs::FOLK_MOUNT_RUNTIME).ok()?;
    let mut record = RuntimeRecord::default();
    for line in content.lines() {
        let Some((key, value)) = line.split_once('=') else {
            continue;
        };
        match key {
            "boot_id" => record.boot_id = value.to_string(),
            "generation" => record.generation = value.parse().unwrap_or(0),
            "provider" => record.provider = (!value.is_empty()).then(|| value.to_string()),
            "result" => record.result = value.to_string(),
            "target_count" => record.target_count = value.parse().ok(),
            "error" => record.error = (!value.is_empty()).then(|| value.to_string()),
            _ => {}
        }
    }
    Some(record)
}

fn record_skipped() {
    let epoch = crate::startup_epoch::current_or_create().unwrap_or_default();
    let record = RuntimeRecord {
        boot_id: epoch.boot_id,
        generation: epoch.generation,
        provider: None,
        result: "skipped".to_string(),
        target_count: None,
        error: None,
    };
    if let Err(e) = write_runtime(&record) {
        warn!("folk mount: failed to record skipped state: {e:#}");
    }
}

enum Reentry {
    Proceed,
    /// A previous cycle in this boot mounted successfully and a soft reboot
    /// re-ran the startup stages. Mounts survive `stop`, so repeating the
    /// provider would stack another layer.
    Carried {
        provider: String,
        target_count: Option<usize>,
    },
}

fn guard_reentrancy(boot_id: &str, generation: u64, provider: Provider) -> Result<Reentry> {
    let Some(record) = read_runtime() else {
        return Ok(Reentry::Proceed);
    };
    if boot_id.is_empty() || record.boot_id != boot_id {
        return Ok(Reentry::Proceed);
    }
    if record.result == "mounting" {
        bail!(
            "Folk Mount left a 'mounting' record for boot {boot_id}; refusing to mount again. \
             Diagnose the residue (work dir / mounts) before rebooting"
        );
    }
    if record.generation != generation {
        if record.result == "mounted" || record.result == "noop" {
            return Ok(Reentry::Carried {
                provider: record.provider.unwrap_or_default(),
                target_count: record.target_count,
            });
        }
        return Ok(Reentry::Proceed);
    }
    bail!(
        "Folk Mount already ran this boot (provider={provider}); refusing to mount again",
        provider = provider.as_str()
    );
}

struct MountLock {
    _file: fs::File,
}

impl MountLock {
    fn acquire() -> Result<Self> {
        fs::create_dir_all(defs::WORKING_DIR)
            .with_context(|| format!("failed to create {}", defs::WORKING_DIR))?;
        let file = fs::OpenOptions::new()
            .create(true)
            .truncate(false)
            .write(true)
            .open(defs::FOLK_MOUNT_LOCK)
            .with_context(|| format!("failed to open {}", defs::FOLK_MOUNT_LOCK))?;
        flock(&file, FlockOperation::NonBlockingLockExclusive)
            .context("another Folk Mount attempt is already running")?;
        Ok(Self { _file: file })
    }
}

struct AndroidOps;

pub fn read_opaque(path: &Path) -> Result<bool> {
    const REPLACE_DIR_XATTR: &str = "trusted.overlay.opaque";
    match extattr::lgetxattr(path, REPLACE_DIR_XATTR) {
        Ok(value) => Ok(String::from_utf8_lossy(&value) == "y"),
        Err(e) if e.0 == libc::ENODATA => Ok(false),
        Err(e) => Err(e).with_context(|| format!("read {REPLACE_DIR_XATTR} of {}", path.display())),
    }
}

impl MountOps for AndroidOps {
    fn read_dir(&self, path: &Path) -> Result<Vec<RealDirEntry>> {
        let mut entries = Vec::new();
        for entry in fs::read_dir(path).with_context(|| format!("read dir {}", path.display()))? {
            let entry = entry.with_context(|| format!("read entry in {}", path.display()))?;
            let meta = fs::symlink_metadata(entry.path())
                .with_context(|| format!("stat {}", entry.path().display()))?;
            if let Some(file_type) =
                NodeFileType::from_entry_meta(folk_mount_plan::entry_meta(&meta))
            {
                entries.push(RealDirEntry {
                    name: entry.file_name().to_string_lossy().into_owned(),
                    file_type,
                });
            } else {
                warn!(
                    "folk mount: ignoring unsupported entry {}",
                    entry.path().display()
                );
            }
        }
        Ok(entries)
    }

    fn symlink_metadata(&self, path: &Path) -> Result<folk_mount_plan::EntryMeta> {
        let meta =
            fs::symlink_metadata(path).with_context(|| format!("stat {}", path.display()))?;
        Ok(folk_mount_plan::entry_meta(&meta))
    }

    fn metadata(&self, path: &Path) -> Result<FileMeta> {
        let meta = fs::metadata(path).with_context(|| format!("stat {}", path.display()))?;
        Ok(FileMeta {
            mode: meta.mode(),
            uid: meta.uid(),
            gid: meta.gid(),
        })
    }

    fn read_link(&self, path: &Path) -> Result<PathBuf> {
        fs::read_link(path).with_context(|| format!("read link {}", path.display()))
    }

    fn exists(&self, path: &Path) -> bool {
        path.exists()
    }

    fn is_dir(&self, path: &Path) -> bool {
        path.is_dir()
    }

    fn create_dir_all(&self, path: &Path) -> Result<()> {
        fs::create_dir_all(path).with_context(|| format!("create dir {}", path.display()))
    }

    fn create_file(&self, path: &Path) -> Result<()> {
        fs::File::create(path).with_context(|| format!("create file {}", path.display()))?;
        Ok(())
    }

    fn symlink(&self, target: &Path, link: &Path) -> Result<()> {
        std::os::unix::fs::symlink(target, link)
            .with_context(|| format!("symlink {} -> {}", link.display(), target.display()))
    }

    fn chmod(&self, path: &Path, mode: u32) -> Result<()> {
        chmod(path, Mode::from_raw_mode(mode)).with_context(|| format!("chmod {}", path.display()))
    }

    fn chown(&self, path: &Path, uid: u32, gid: u32) -> Result<()> {
        chown(path, Some(Uid::from_raw(uid)), Some(Gid::from_raw(gid)))
            .with_context(|| format!("chown {}", path.display()))
    }

    fn lgetfilecon(&self, path: &Path) -> Result<String> {
        crate::restorecon::lgetfilecon(path)
    }

    fn lsetfilecon(&self, path: &Path, con: &str) -> Result<()> {
        crate::restorecon::lsetfilecon(path, con)
    }

    fn mount_tmpfs(&self, name: &str, target: &Path) -> Result<()> {
        mount(name, target, "tmpfs", MountFlags::empty(), None)
            .with_context(|| format!("mount tmpfs on {}", target.display()))
    }

    fn mount_bind(&self, source: &Path, target: &Path) -> Result<()> {
        mount_bind(source, target)
            .with_context(|| format!("bind {} -> {}", source.display(), target.display()))
    }

    fn mount_move(&self, source: &Path, target: &Path) -> Result<()> {
        mount_move(source, target)
            .with_context(|| format!("move {} -> {}", source.display(), target.display()))
    }

    fn make_private(&self, path: &Path) -> Result<()> {
        mount_change(
            path,
            MountPropagationFlags::PRIVATE | MountPropagationFlags::REC,
        )
        .with_context(|| format!("make {} private", path.display()))
    }

    fn unmount_detach(&self, path: &Path) -> Result<()> {
        unmount(path, UnmountFlags::DETACH).with_context(|| format!("detach {}", path.display()))
    }
}

fn collect_plan() -> Result<Option<Node>> {
    let cfg = folk_mount_plan::PlanConfig::new(
        Path::new(defs::MODULE_DIR),
        Path::new("/"),
        Path::new("/system"),
    );
    let fs = folk_mount_plan::StdFs::new(read_opaque as fn(&Path) -> Result<bool>);
    folk_mount_plan::collect_module_files(&fs, &cfg, |path| {
        crate::module::read_module_prop(path)
            .is_ok_and(|props| crate::metamodule::is_metamodule(&props))
    })
}

fn prepare_work_dir(work_dir: &Path) -> Result<()> {
    if work_dir.is_symlink() {
        bail!(
            "Folk Mount work dir {} is a symlink, refusing",
            work_dir.display()
        );
    }
    if is_mount_point(work_dir) {
        bail!(
            "Folk Mount work dir {} is already a mount point, refusing",
            work_dir.display()
        );
    }
    fs::create_dir_all(work_dir)
        .with_context(|| format!("failed to create {}", work_dir.display()))?;
    chmod(work_dir, Mode::from_raw_mode(0o700))
        .with_context(|| format!("chmod {}", work_dir.display()))?;
    chown(work_dir, Some(Uid::from_raw(0)), Some(Gid::from_raw(0)))
        .with_context(|| format!("chown {}", work_dir.display()))?;
    Ok(())
}

fn is_mount_point(path: &Path) -> bool {
    let Ok(canonical) = path.canonicalize() else {
        return false;
    };
    let Ok(mounts) = fs::read_to_string("/proc/self/mounts") else {
        return false;
    };
    mounts.lines().any(|line| {
        let mut fields = line.split_whitespace();
        let _source = fields.next();
        fields
            .next()
            .is_some_and(|mount_point| Path::new(mount_point) == canonical)
    })
}

fn ensure_init_mnt_ns() -> Result<()> {
    let self_ns = fs::read_link("/proc/self/ns/mnt");
    let init_ns = fs::read_link("/proc/1/ns/mnt");
    match (self_ns, init_ns) {
        (Ok(current), Ok(init)) if current == init => Ok(()),
        (Ok(_), Ok(_)) => {
            info!("folk mount: switching to PID 1 mount namespace");
            crate::utils::switch_mnt_ns(1)
        }
        _ => {
            warn!("folk mount: cannot compare mount namespaces, continuing");
            Ok(())
        }
    }
}

fn run_builtin() -> (MountOutcome, Option<anyhow::Error>) {
    // The legacy partition layout only concerns the built-in engine; a
    // metamodule owns its own modules and is never rewritten.
    if let Err(e) = crate::module_layout::prepare_folk_mount_modules() {
        return (MountOutcome::failed(Provider::Builtin), Some(e));
    }

    let plan = match collect_plan() {
        Ok(plan) => plan,
        Err(e) => return (MountOutcome::failed(Provider::Builtin), Some(e)),
    };
    if plan.is_none() {
        info!("folk mount: no modules to mount, skipping");
        return (MountOutcome::empty(Provider::Builtin), None);
    }

    let work_dir = Path::new(defs::FOLK_MOUNT_WORK_DIR);
    if let Err(e) = prepare_work_dir(work_dir) {
        return (MountOutcome::failed(Provider::Builtin), Some(e));
    }

    let report = folk_mount_plan::run_mount(
        plan,
        Path::new("/"),
        work_dir,
        defs::FOLK_MOUNT_FS_NAME,
        &AndroidOps,
    );
    let outcome = MountOutcome {
        provider: Provider::Builtin,
        target_count: report.outcome.target_count,
        skipped_count: report.outcome.skipped_count,
        partial: report.outcome.partial,
        residue: report.outcome.residue,
        noop: report.error.is_none() && report.outcome.target_count == 0,
    };
    (outcome, report.error)
}

fn run_metamodule() -> Result<MountOutcome> {
    let has_script = crate::metamodule::get_metamodule_path()
        .is_some_and(|path| path.join(defs::METAMODULE_MOUNT_SCRIPT).exists());
    crate::metamodule::exec_mount_script(defs::MODULE_DIR)?;
    let mut outcome = MountOutcome::empty(Provider::Metamodule);
    outcome.noop = !has_script;
    Ok(outcome)
}

pub fn mount_modules() -> Result<MountOutcome> {
    let (outcome, error) = run_builtin();
    match error {
        Some(source) => Err(MountFailure { outcome, source }.into()),
        None => Ok(outcome),
    }
}

enum ProviderRun {
    Ok(MountOutcome),
    Failed {
        outcome: MountOutcome,
        error: anyhow::Error,
    },
}

fn run_provider(provider: Provider) -> ProviderRun {
    match provider {
        Provider::Metamodule => match run_metamodule() {
            Ok(outcome) => ProviderRun::Ok(outcome),
            Err(error) => ProviderRun::Failed {
                outcome: MountOutcome::failed(Provider::Metamodule),
                error,
            },
        },
        Provider::Builtin => match mount_modules() {
            Ok(outcome) => ProviderRun::Ok(outcome),
            Err(error) => {
                let outcome = error.downcast_ref::<MountFailure>().map_or_else(
                    || MountOutcome::failed(Provider::Builtin),
                    |failure| failure.outcome.clone(),
                );
                ProviderRun::Failed { outcome, error }
            }
        },
        Provider::None => ProviderRun::Ok(MountOutcome::empty(Provider::None)),
    }
}

pub fn mount_selected_provider(superkey: Option<String>) -> Result<MountOutcome> {
    if crate::utils::has_magisk() {
        warn!("folk mount: Magisk detected, skip module mount");
        record_skipped();
        return Ok(MountOutcome::empty(Provider::Builtin));
    }
    if crate::utils::is_safe_mode(superkey) {
        warn!("folk mount: safe mode, skip module mount");
        record_skipped();
        return Ok(MountOutcome::empty(Provider::Builtin));
    }

    let configured = resolve_provider()?;
    let mut provider = configured;
    let epoch = crate::startup_epoch::current_or_create()?;
    if provider == Provider::None {
        info!("folk mount: mounting is disabled (mode=off)");
        finish_runtime(&epoch, provider, "disabled", None, None, Some(configured));
        return Ok(MountOutcome::empty(Provider::None));
    }
    ensure_init_mnt_ns()?;

    let boot_id = epoch.boot_id.clone();

    // A provider that stopped an earlier cycle does not get to run again on
    // its own: the boot would stop the same way. The built-in engine takes
    // over; a recorded built-in failure is only reported.
    if let Some(record) = mount_guard::read(inflight_path())
        && mount_guard::died(inflight_path())
        && record.provider == provider.as_str()
    {
        warn!(
            "folk mount: the {} never finished, so this boot does not repeat it",
            record.describe()
        );
        if provider != Provider::Builtin {
            provider = Provider::Builtin;
        }
    }

    let _lock = MountLock::acquire()?;
    match guard_reentrancy(&boot_id, epoch.generation, provider)? {
        Reentry::Proceed => {}
        Reentry::Carried {
            provider: previous,
            target_count,
        } => {
            info!(
                "folk mount: modules are still mounted from the previous userspace cycle \
                 (provider={previous}); not mounting again"
            );
            finish_runtime(
                &epoch,
                provider,
                "mounted",
                target_count,
                None,
                Some(configured),
            );
            let mut outcome = MountOutcome::empty(provider);
            outcome.noop = false;
            outcome.target_count = target_count.unwrap_or(0);
            return Ok(outcome);
        }
    }

    write_runtime(&RuntimeRecord {
        boot_id: boot_id.clone(),
        generation: epoch.generation,
        provider: Some(provider.as_str().to_string()),
        result: "mounting".to_string(),
        target_count: None,
        error: None,
    })?;

    // Written before the provider runs and cleared at boot-completed: a
    // provider that breaks path resolution never gets to clear it, and the
    // next cycle reads it back.
    if let Err(e) = mount_guard::begin(
        inflight_path(),
        provider.as_str(),
        &format!(
            "mode={} configured={}",
            provider.as_str(),
            configured.as_str()
        ),
        &boot_id,
        epoch.generation,
    ) {
        warn!("folk mount: could not record the injection step: {e:#}");
    }

    let run = run_provider(provider);
    match run {
        ProviderRun::Ok(outcome) => {
            let result = if outcome.noop { "noop" } else { "mounted" };
            log::debug!(
                "folk mount: provider={} targets={} skipped={}",
                outcome.provider.as_str(),
                outcome.target_count,
                outcome.skipped_count
            );
            finish_runtime(
                &epoch,
                provider,
                result,
                (provider != Provider::Metamodule).then_some(outcome.target_count),
                None,
                Some(configured),
            );
            Ok(outcome)
        }
        ProviderRun::Failed { outcome, error } => {
            let result = if outcome.partial { "partial" } else { "failed" };
            warn!(
                "folk mount: provider={} {} (targets={}, skipped={}, residue={:?}): {error:#}",
                outcome.provider.as_str(),
                result,
                outcome.target_count,
                outcome.skipped_count,
                outcome.residue
            );
            finish_runtime(
                &epoch,
                provider,
                result,
                (provider != Provider::Metamodule).then_some(outcome.target_count),
                Some(format!("{error:#}")),
                Some(configured),
            );
            Err(error)
        }
    }
}

fn inflight_path() -> &'static Path {
    Path::new(defs::MOUNT_INFLIGHT)
}

fn finish_runtime(
    epoch: &crate::startup_epoch::StartupEpoch,
    provider: Provider,
    result: &str,
    target_count: Option<usize>,
    error: Option<String>,
    configured: Option<Provider>,
) {
    let record = RuntimeRecord {
        boot_id: epoch.boot_id.clone(),
        generation: epoch.generation,
        provider: Some(provider.as_str().to_string()),
        result: result.to_string(),
        target_count,
        error,
    };
    if let Err(e) = write_runtime(&record) {
        warn!("folk mount: failed to record runtime state: {e:#}");
    }
    log_mount(&record, configured);
}

fn log_mount(record: &RuntimeRecord, configured: Option<Provider>) {
    let mut body = format!(
        "--- folk mount boot={} generation={} provider={} result={}",
        record.boot_id,
        record.generation,
        record.provider.as_deref().unwrap_or("none"),
        record.result
    );
    if let Some(configured) = configured {
        let _ = write!(body, " configured={}", configured.as_str());
    }
    let _ = writeln!(body);
    if let Some(count) = record.target_count {
        let _ = writeln!(body, "target_count={count}");
    }
    if let Some(error) = &record.error {
        let _ = writeln!(body, "error={error}");
    }
    if let Err(e) =
        mount_guard::append_log(Path::new(defs::MOUNT_LOG), &body, defs::MOUNT_LOG_MAX_BYTES)
    {
        warn!("folk mount: could not write the mount log: {e:#}");
    }
}

#[must_use]
pub fn boot_provider() -> Option<String> {
    let boot_id = current_boot_id()?;
    read_runtime()
        .filter(|record| record.boot_id == boot_id)
        .and_then(|record| record.provider)
}

pub fn print_status(as_json: bool) -> Result<()> {
    let (metamodule_id, metamodule_enabled) = metamodule_state();
    let (configured_mode, config_error) = match read_mount_mode() {
        Ok(mode) => (Some(mode), None),
        Err(e) => (None, Some(format!("{e:#}"))),
    };
    let next_provider = configured_mode.map(|mode| provider_for(mode, metamodule_enabled));

    let boot_id = current_boot_id();
    let runtime = read_runtime();
    let (boot_id, boot_provider, boot_result, target_count, runtime_error) =
        match (&runtime, &boot_id) {
            (Some(record), Some(current)) if &record.boot_id == current => (
                Some(record.boot_id.clone()),
                record.provider.clone(),
                if record.result.is_empty() {
                    "unknown".to_string()
                } else {
                    record.result.clone()
                },
                record.target_count,
                record.error.clone(),
            ),
            _ => (None, None, "unknown".to_string(), None, None),
        };
    let error = config_error.or(runtime_error);

    use std::io::Write as _;
    let stdout = std::io::stdout();
    let mut out = stdout.lock();
    if as_json {
        writeln!(
            out,
            "{}",
            json!({
                "schema_version": 1,
                "configured_mode": configured_mode.map(MountMode::as_str),
                "next_provider": next_provider.map(Provider::as_str),
                "metamodule_id": metamodule_id,
                "metamodule_enabled": metamodule_enabled,
                "boot_id": boot_id,
                "boot_provider": boot_provider,
                "boot_result": boot_result,
                "target_count": target_count,
                "kernel_umount_supported": false,
                "error": error,
            })
        )
        .context("failed to write mount status")?;
    } else {
        writeln!(out, "schema_version=1").context("failed to write mount status")?;
        writeln!(
            out,
            "configured_mode={}",
            configured_mode.map_or("", MountMode::as_str)
        )
        .context("failed to write mount status")?;
        writeln!(
            out,
            "next_provider={}",
            next_provider.map_or("", Provider::as_str)
        )
        .context("failed to write mount status")?;
        writeln!(
            out,
            "metamodule_id={}",
            metamodule_id.as_deref().unwrap_or("")
        )
        .context("failed to write mount status")?;
        writeln!(out, "metamodule_enabled={metamodule_enabled}")
            .context("failed to write mount status")?;
        writeln!(out, "boot_id={}", boot_id.as_deref().unwrap_or(""))
            .context("failed to write mount status")?;
        writeln!(
            out,
            "boot_provider={}",
            boot_provider.as_deref().unwrap_or("")
        )
        .context("failed to write mount status")?;
        writeln!(out, "boot_result={boot_result}").context("failed to write mount status")?;
        writeln!(
            out,
            "target_count={}",
            target_count.map_or_else(String::new, |count| count.to_string())
        )
        .context("failed to write mount status")?;
        writeln!(out, "kernel_umount_supported=false").context("failed to write mount status")?;
        writeln!(out, "error={}", error.as_deref().unwrap_or(""))
            .context("failed to write mount status")?;
    }
    out.flush().context("failed to flush mount status")?;
    Ok(())
}

pub fn set_mode(mode: &str) -> Result<()> {
    let Some(parsed) = MountMode::parse(mode) else {
        bail!("invalid mount mode {mode:?}; expected one of: auto, builtin, metamodule, off");
    };
    write_mount_mode(parsed)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn mode_tokens_round_trip() {
        for mode in [
            MountMode::Auto,
            MountMode::Builtin,
            MountMode::Metamodule,
            MountMode::Off,
        ] {
            assert_eq!(MountMode::parse(mode.as_str()), Some(mode));
        }
        assert_eq!(MountMode::parse("  auto\n"), Some(MountMode::Auto));
        assert_eq!(MountMode::parse("nomount"), None);
    }

    #[test]
    fn provider_selection_follows_mode_and_metamodule_state() {
        assert_eq!(provider_for(MountMode::Auto, true), Provider::Metamodule);
        assert_eq!(provider_for(MountMode::Auto, false), Provider::Builtin);
        assert_eq!(provider_for(MountMode::Builtin, true), Provider::Builtin);
        assert_eq!(
            provider_for(MountMode::Metamodule, false),
            Provider::Metamodule
        );
        assert_eq!(provider_for(MountMode::Off, true), Provider::None);
    }
}
