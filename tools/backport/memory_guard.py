# SPDX-License-Identifier: Apache-2.0
"""macOS backport development guard. Private output stays under .gradle."""
import argparse
import ctypes as C
import fcntl
import json
import os
from pathlib import Path
import re
import signal
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[2]
LOCAL = ROOT / '.gradle/backport-local'
LAUNCH = LOCAL / 'launch.nosync'
PACK = LOCAL / 'noodlebox-test.nosync/production'
MIB = 1 << 20
INTERVAL = 3
LIB = C.CDLL(None, use_errno=True)


def sysvalue(key, typ=C.c_uint64):
    value = typ()
    size = C.c_size_t(C.sizeof(value))
    if LIB.sysctlbyname(key.encode(), C.byref(value), C.byref(size), None, 0):
        raise OSError(C.get_errno(), key)
    return value


def usage(pid):
    # Darwin sys/resource.h rusage_info_v2, UUID followed by 18 uint64_t.
    data = (C.c_uint64 * 20)()
    if LIB.proc_pid_rusage(pid, 2, C.byref(data)):
        raise OSError(C.get_errno(), 'proc_pid_rusage')
    return dict(rss=data[8] // MIB, footprint=data[9] // MIB, start=data[10])


def snapshot(pid=None):
    page = sysvalue('hw.pagesize').value
    pressure = sysvalue('kern.memorystatus_vm_pressure_level', C.c_int).value
    # struct xsw_usage begins with total, available and used (bytes).
    swap = sysvalue('vm.swapusage', C.c_uint64 * 4)[2] // MIB
    vm = subprocess.check_output(['/usr/bin/vm_stat'], text=True, timeout=3)
    pages = {k: int(v) for k, v in re.findall(r'^([^:\n]+):\s+(\d+)\.', vm, re.M)}
    row = dict(wall=int(time.time()), capacity=sysvalue('hw.memsize').value // MIB,
               pressure=pressure, swap=swap, monitor=usage(os.getpid())['footprint'])
    for label, field in [('compressed', 'Pages occupied by compressor'),
                         ('stored', 'Pages stored in compressor'), ('free', 'Pages free'),
                         ('wired', 'Pages wired down'), ('swapout', 'Swapouts'),
                         ('fileBacked', 'File-backed pages'), ('inactive', 'Pages inactive')]:
        row[label] = pages[field] * page // MIB
    if pid:
        row.update(pid=pid, **usage(pid))
    # No arguments, personal paths, environment values or identifiers in the journal.
    listing = subprocess.check_output(['/bin/ps', '-axo', 'pid=,ppid=,rss=,comm='], text=True, timeout=3)
    dev = []
    for line in listing.splitlines():
        fields = line.split(None, 3)
        if len(fields) != 4:
            continue
        proc, parent, rss, command = fields
        name = Path(command).name
        if not re.match(r'^(java$|javaw$|javac|jfr|jcmd|gradle|clang|swift|python|metal|MTLCompiler|codex|chatgpt|vmmap|heap$)', name, re.I):
            continue
        record = dict(name=name, pid=int(proc), ppid=int(parent), rss=int(rss)//1024)
        try:
            record['footprint'] = usage(int(proc))['footprint']
        except OSError:
            pass  # e.g. a short-lived compiler or another user's service
        dev.append(record)
    row['dev'] = dev
    return row


def classify(row, initial, start=False):
    """Conservative M6 policy, MiB. Physical footprint already overlaps heap and Metal."""
    cap = row['capacity']
    fp = row.get('footprint', 0)
    used = row['swap']
    growth = used - initial['swap']
    if row['pressure'] not in (1, 2):
        return 'stop', 'critical or unknown kernel pressure'
    if fp >= cap * .625 or growth >= 1024 or used >= 4096 or row['compressed'] >= cap * .32:
        return 'stop', 'footprint, swap or compressor ceiling'
    if row['pressure'] == 2 or fp >= cap * .55 or growth >= 512 or used >= 2560 or row['compressed'] >= cap * .24:
        return 'warn', 'memory headroom'
    if start and any(p['name'] in ('java', 'javaw', 'javac', 'jfr', 'heap') for p in row['dev']):
        return 'warn', 'another JVM or diagnostic process'
    return 'ok', ''


def report(row):
    print(json.dumps(row, separators=(',', ':')), flush=True)


def telemetry(log, progress):
    # Read only appended probe output. Never rescan an entire game log.
    lines = log.readlines(262144)
    for line in lines:
        if 'PROBE lifecycle wall=' in line:
            progress.update({k: int(v) for k, v in re.findall(
                r'(wall|heapMiB|committedMiB|directMiB|gpuMiB|collections|gcMs|frames|thermal)=(\d+)', line)})
        if 'PROBE command ' in line or 'PROBE control ' in line:
            progress['activity'] = int(time.monotonic())
        if 'Starting integrated minecraft server version ' in line:
            progress['worlds'] = progress.get('worlds', 0) + 1
            progress['saved'] = False
        if 'All dimensions are saved' in line:
            if not progress.get('saved'):
                progress['saves'] = progress.get('saves', 0) + 1
            progress['saved'] = True
        if 'Stopping!' in line:
            progress['stopping'] = True
    return bool(lines)


def shutdown(base):
    # Supersede a pending probe operation without deleting its evidence.
    control = base.with_suffix('.control')
    if control.exists():
        try:
            control.rename(base.with_suffix('.interrupted-' + str(time.time_ns())))
        except FileNotFoundError:
            pass
    tmp = base.with_suffix('.guard-stop')
    tmp.write_text('stop\n')
    tmp.replace(control)


def run(args, initial):
    n = str(args.run)
    base = LAUNCH / n
    launcher = PACK / ('pack' + n + '.py')
    if not launcher.is_file() or launcher.resolve().parent != PACK or any(LAUNCH.glob(n + '.*')):
        raise SystemExit('Require a fresh number and its isolated production launcher')
    if 'PROBE_GUARD' not in launcher.read_text():
        raise SystemExit('Launcher requires watchdog-enabled test helper')
    signals = []
    for sig in (signal.SIGINT, signal.SIGTERM, signal.SIGHUP):
        signal.signal(sig, lambda number, frame: signals.append(number))
    with base.with_suffix('.memory.jsonl').open('x', buffering=1) as journal, \
            base.with_suffix('.log').open('x') as out, \
            base.with_suffix('.log').open(errors='replace') as log:
        def record(row):
            journal.write(json.dumps(row, separators=(',', ':')) + '\n')
        record(dict(initial, deadline=args.seconds, idle=args.idle))
        pulse = base.with_suffix('.pulse')
        pulse.touch(exist_ok=False)
        env = dict(os.environ, PROBE_GUARD=str(pulse))
        child = subprocess.Popen([sys.executable, '-B', str(launcher), n, 'pack'], cwd=ROOT,
                                 env=env, stdout=out, stderr=subprocess.STDOUT, start_new_session=True)
        start = time.monotonic()
        progress = dict(activity=int(start))
        reason = ''
        warnings = 0
        try:
            while child.poll() is None:
                row = snapshot(child.pid)
                telemetry(log, progress)
                now = time.monotonic()
                state, detail = classify(row, initial)
                warnings = warnings + 1 if state == 'warn' else 0
                if signals:
                    reason = 'operator interruption'
                elif state == 'stop' or warnings >= 3:
                    reason = detail
                elif now - start >= args.seconds:
                    reason = 'time limit'
                elif now - progress['activity'] >= args.idle:
                    reason = 'no test commands'
                row.update(elapsed=round(now-start, 2), state=state, reason=reason or detail, probe=progress)
                record(row)
                if reason:
                    break
                pulse.touch()
                try:
                    child.wait(timeout=INTERVAL)
                except subprocess.TimeoutExpired:
                    pass
        except Exception as error:
            if child.poll() is None:
                reason = 'monitor failure ' + type(error).__name__
        finally:
            if child.poll() is None:
                shutdown(base)
                record(dict(stop=reason or 'guard exit', wall=int(time.time())))
                # Never signal another JVM or force-kill a saving client.
                try:
                    child.wait(timeout=45)
                except subprocess.TimeoutExpired:
                    record(dict(unresponsive=child.pid))
                    raise SystemExit('Check isolated client immediately. Save request outstanding.')
        # A reload can produce more than the per-sample read limit. At EOF
        # drain the tail in bounded chunks before certifying the final save.
        while telemetry(log, progress):
            pass
        if not reason and (not progress.get('worlds') or progress.get('worlds') != progress.get('saves')):
            reason = 'incomplete world save evidence'
        final = dict(pid=child.pid, exit=child.returncode, reason=reason, probe=progress)
        record(final)
        report(final)
        return int(bool(reason or child.returncode or not progress.get('stopping')))


def build(args, initial):
    if not re.fullmatch(r'[a-z]+[0-9]+[a-z]?', args.build):
        raise SystemExit('Use a new letter and number build label')
    output = LOCAL / 'noodlebox-test.nosync/revision-dec27'
    init = output / (args.build + '.init.gradle')
    if not init.is_file():
        raise SystemExit('Missing isolated Gradle output configuration')
    command = ['sh', str(LOCAL / 'terrain-gradle'), '--no-daemon', '--no-parallel', '--max-workers=2',
               '-Dorg.gradle.jvmargs=-Xmx2G -XX:ActiveProcessorCount=2', '-I', str(init),
               ':metal:remapJar', ':metal:verifyProductionTargets', ':metal:verifyBackportGpu']
    with (output / (args.build + '.memory.jsonl')).open('x', buffering=1) as journal:
        journal.write(json.dumps(initial) + '\n')
        proc = subprocess.Popen(command, env=dict(os.environ, MTL_DEBUG_LAYER='1'), cwd=ROOT)
        warnings = 0
        try:
            while proc.poll() is None:
                row = snapshot()
                row['footprint'] = max((p.get('footprint', 0) for p in row['dev'] if p['name'] == 'java'), default=0)
                state, reason = classify(row, initial)
                journal.write(json.dumps(dict(row, state=state, reason=reason)) + '\n')
                warnings = warnings + 1 if state == 'warn' else 0
                if state == 'stop' or warnings >= 3:
                    raise SystemExit('Cancelling build for ' + reason)
                try:
                    proc.wait(timeout=INTERVAL)
                except subprocess.TimeoutExpired:
                    pass
        finally:
            if proc.poll() is None:
                proc.send_signal(signal.SIGINT)
                proc.wait(timeout=30)
        return proc.returncode


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    actions = parser.add_mutually_exclusive_group()
    actions.add_argument('--run', type=int)
    actions.add_argument('--build')
    parser.add_argument('--seconds', type=int, default=420)
    parser.add_argument('--idle', type=int, default=150)
    args = parser.parse_args()
    if not (30 <= args.seconds <= 8400 and 30 <= args.idle <= 300):
        parser.error('Deadline 30..8400 s, idle limit 30..300 s')
    with (LAUNCH / '.memory.lock').open('a') as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        initial = snapshot()
        state, why = classify(initial, initial, True)
        report(dict(initial, state=state, reason=why))
        if state != 'ok':
            return 2
        if args.build:
            return build(args, initial)
        if args.run is not None:
            return run(args, initial)
        return 0


if __name__ == '__main__':
    sys.exit(main())
