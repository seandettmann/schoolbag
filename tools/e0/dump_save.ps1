# Schoolbag E0: dump the layout of a COPY of a Binding of Isaac Repentance+ save.
# Windows PowerShell 5.1, no modules, nothing to install. Never writes to the save.
#   powershell -ExecutionPolicy Bypass -File dump_save.ps1 <path to the COPY, or a folder holding copies>
#   powershell -ExecutionPolicy Bypass -File dump_save.ps1 -SelfTest
# Writes save_dump.txt next to this script. Port of reference/dump_save.py (same logic, same output).
param(
    [Parameter(Position = 0)][string]$Path,
    [switch]$SelfTest
)

$Magic = 'ISAACNGSAVE09R  '
$HdrLen = 20
$MaxHex = 64

function U32([byte[]]$b, [int]$o) { return [BitConverter]::ToUInt32($b, $o) }
function I32([byte[]]$b, [int]$o) { return [BitConverter]::ToInt32($b, $o) }

function Width([long]$id) {
    if ($id -eq 1 -or $id -eq 4) { return 1 }
    if ($id -eq 2 -or $id -eq 3) { return 4 }
    return 0
}

# Each byte as 2 hex digits; runs of 6 or more printable ASCII bytes become '**'.
function MaskedCells([byte[]]$b) {
    $cells = New-Object System.Collections.Generic.List[string]
    $i = 0
    $n = $b.Length
    while ($i -lt $n) {
        $j = $i
        while ($j -lt $n -and $b[$j] -ge 0x20 -and $b[$j] -le 0x7E) { $j++ }
        if (($j - $i) -ge 6) {
            for ($k = $i; $k -lt $j; $k++) { $cells.Add('**') }
            $i = $j
        } else {
            $cells.Add(('{0:x2}' -f $b[$i]))
            $i++
        }
    }
    return , $cells
}

function AddHexLines($out, [byte[]]$b) {
    $cells = MaskedCells $b
    $arr = $cells.ToArray()
    for ($k = 0; $k -lt $arr.Length; $k += 16) {
        $end = [Math]::Min($k + 15, $arr.Length - 1)
        $out.Add(('    +{0:x4}: {1}' -f $k, ($arr[$k..$end] -join ' ')))
    }
}

# $cells: list of strings; $per: how many per line
function AddCellLines($out, $cells, [int]$per) {
    $arr = $cells.ToArray()
    for ($k = 0; $k -lt $arr.Length; $k += $per) {
        $end = [Math]::Min($k + $per - 1, $arr.Length - 1)
        $out.Add('    ' + ($arr[$k..$end] -join ' '))
    }
}

function AddPairs($out, $ids, $vals) {
    $cells = New-Object System.Collections.Generic.List[string]
    for ($k = 0; $k -lt $ids.Count; $k++) { $cells.Add(('{0}:{1}' -f $ids[$k], $vals[$k])) }
    AddCellLines $out $cells 8
}

function AddIds($out, $ids) {
    $cells = New-Object System.Collections.Generic.List[string]
    foreach ($i in $ids) { $cells.Add([string]$i) }
    AddCellLines $out $cells 16
}

function Sub([byte[]]$b, [int]$start, [int]$len) {
    if ($len -le 0) { return , (New-Object byte[] 0) }
    $r = New-Object byte[] $len
    [Array]::Copy($b, $start, $r, 0, $len)
    return , $r
}

function WalkChunks([byte[]]$data, $out) {
    $chunks = New-Object System.Collections.Generic.List[object]
    $pos = $HdrLen
    $n = $data.Length
    $stopped = $false
    while ($chunks.Count -lt 32) {
        if ($pos -eq $n) { $out.Add("end of file reached cleanly at offset $pos"); $stopped = $true; break }
        if ($pos + 12 -gt $n) { $out.Add(("STOPPED at offset {0}: {1} bytes left, a chunk header needs 12" -f $pos, ($n - $pos))); $stopped = $true; break }
        $cid = [long](U32 $data $pos); $size = [long](U32 $data ($pos + 4)); $count = [long](U32 $data ($pos + 8))
        if ($cid -eq 0 -or $cid -gt 64) {
            $out.Add(("STOPPED at offset {0}: chunk id {1} is not plausible (size {2}, count {3})" -f $pos, $cid, $size, $count))
            $stopped = $true; break
        }
        $ent = $pos + 12
        $w = Width $cid
        $candNames = @(); $candLens = @()
        if ($w -gt 0) { $candNames += 'count*width'; $candLens += ($count * $w) }
        $candNames += 'size'; $candLens += $size
        $candNames += 'count'; $candLens += $count
        $chosen = -1
        for ($c = 0; $c -lt $candNames.Count; $c++) {
            $end = $ent + $candLens[$c]
            if ($end -le $n) {
                if ($end -eq $n) { $chosen = $c; break }
                if ($end + 12 -le $n) {
                    $nid = [long](U32 $data ([int]$end))
                    if ($nid -ge 1 -and $nid -le 64) { $chosen = $c; break }
                }
            }
        }
        $tentative = ($chosen -lt 0)
        if ($tentative) { $chosen = 0 }
        $name = $candNames[$chosen]; $ln = $candLens[$chosen]
        $avail = [Math]::Max([long]0, [Math]::Min([long]$ln, [long]($n - $ent)))
        $notes = New-Object System.Collections.Generic.List[string]
        if ($w -gt 0) {
            $cw = $count * $w
            if ($size -eq $cw) { $m = 'matches' } else { $m = 'DIFFERS from' }
            $notes.Add("size field $m count*width ($cw)")
            if ($name -ne 'count*width') { $notes.Add("length taken from $name, not count*width: layout differs from the mod's assumption") }
        } else {
            $notes.Add("unknown chunk, length taken from $name")
        }
        if ($avail -lt $ln) { $notes.Add("CUT SHORT: needs $ln bytes, only $avail present") }
        $chunks.Add([pscustomobject]@{
            id = $cid; off = $pos; size = $size; count = $count; ent = $ent; ln = $ln; avail = $avail
            data = (Sub $data ([int]$ent) ([int]$avail)); notes = $notes
        })
        $pos = $ent + $ln
        if ($tentative) {
            if ($pos + 4 -le $n) { $nidText = 'id ' + [string](U32 $data ([int]$pos)) } else { $nidText = 'no bytes' }
            $out.Add("STOPPED after chunk ${cid}: the next chunk header at offset $pos is not plausible ($nidText)")
            $stopped = $true; break
        }
    }
    if (-not $stopped) { $out.Add('STOPPED: more than 32 chunks') }
    return , $chunks
}

function DumpSave([string]$name, [byte[]]$data) {
    $out = New-Object System.Collections.Generic.List[string]
    $out.Add("=== $name ===")
    $out.Add(("size: {0} bytes" -f $data.Length))
    if ($data.Length -lt $HdrLen) {
        $out.Add('HEADER: file is shorter than the 20-byte header; nothing more can be read')
        return , $out
    }
    $head = [System.Text.Encoding]::ASCII.GetString((Sub $data 0 16))
    if ($head -ceq $Magic) {
        $out.Add('header: "ISAACNGSAVE09R  " OK')
    } else {
        $out.Add('header: MISMATCH, first 16 bytes: ' + ((MaskedCells (Sub $data 0 16)) -join ' ') + ' (carrying on anyway)')
    }
    $out.Add(('stored checksum (bytes 16 to 19): 0x{0:x8} (NOT verified: the algorithm is not in docs/notes-data.md or the mod)' -f (U32 $data 16)))
    $out.Add('')
    $out.Add('chunk table:')
    $chunks = @()
    $walkNotes = New-Object System.Collections.Generic.List[string]
    try { $chunks = WalkChunks $data $walkNotes } catch { $walkNotes.Add("ERROR walking chunks: $($_.Exception.Message)") }
    foreach ($c in $chunks) {
        $out.Add(('  id={0} offset={1} size={2} count={3} entries_at={4} bytes_used={5}' -f $c.id, $c.off, $c.size, $c.count, $c.ent, $c.ln))
        foreach ($t in $c.notes) { $out.Add("    note: $t") }
    }
    foreach ($t in $walkNotes) { $out.Add("  $t") }
    $out.Add('')
    $out.Add("first 64 bytes of each chunk's entries (printable runs of 6+ bytes are masked as **):")
    foreach ($c in $chunks) {
        $out.Add("  chunk $($c.id):")
        $first = $c.data
        if ($first.Length -gt $MaxHex) { $first = Sub $first 0 $MaxHex }
        AddHexLines $out $first
    }
    $by = @{}
    foreach ($c in $chunks) { if (-not $by.ContainsKey([int]$c.id)) { $by[[int]$c.id] = $c } }
    $out.Add('')

    $out.Add('achievements (chunk 1, one byte each, index = achievement id):')
    try {
        if (-not $by.ContainsKey(1)) { $out.Add('  chunk 1 not found') } else {
            $d = $by[1].data
            $ids = New-Object System.Collections.Generic.List[int]; $odd = 0
            for ($i = 0; $i -lt $d.Length; $i++) { if ($d[$i] -eq 1) { $ids.Add($i) } elseif ($d[$i] -gt 1) { $odd++ } }
            $out.Add(('  entries: {0}, unlocked: {1}, bytes other than 0 or 1: {2}' -f $d.Length, $ids.Count, $odd))
            AddIds $out $ids
        }
    } catch { $out.Add("  ERROR: $($_.Exception.Message)") }
    $out.Add('')

    $out.Add('collection (chunk 4, byte per item id, 1 = seen):')
    try {
        if (-not $by.ContainsKey(4)) { $out.Add('  chunk 4 not found') } else {
            $d = $by[4].data
            $ids = New-Object System.Collections.Generic.List[int]; $odd = 0
            for ($i = 0; $i -lt $d.Length; $i++) { if ($d[$i] -eq 1) { $ids.Add($i) } elseif ($d[$i] -gt 1) { $odd++ } }
            $out.Add(('  entries: {0}, seen: {1}, bytes other than 0 or 1: {2}' -f $d.Length, $ids.Count, $odd))
            AddIds $out $ids
        }
    } catch { $out.Add("  ERROR: $($_.Exception.Message)") }
    $out.Add('')

    $out.Add('EventCounters (chunk 2, 4-byte signed values):')
    try {
        if (-not $by.ContainsKey(2)) { $out.Add('  chunk 2 not found') } else {
            $c2 = $by[2]; $d = $c2.data
            $m = [int][Math]::Floor($d.Length / 4)
            $vals = New-Object 'int[]' $m
            for ($i = 0; $i -lt $m; $i++) { $vals[$i] = I32 $d (4 * $i) }
            if ($m -ge 491) { $yn = 'yes' } else { $yn = 'NO' }
            $out.Add(("  entries: {0} declared, {1} readable; the mod's plan needs at least 491: {2}" -f $c2.count, $m, $yn))
            $nzIds = New-Object System.Collections.Generic.List[int]; $nzVals = New-Object System.Collections.Generic.List[int]
            for ($i = 0; $i -lt $m; $i++) { if ($vals[$i] -ne 0) { $nzIds.Add($i); $nzVals.Add($vals[$i]) } }
            $out.Add(('  non-zero counters (id:value), {0} of them:' -f $nzIds.Count))
            AddPairs $out $nzIds $nzVals
            $out.Add('  completion marks per docs/notes-data.md (0 none, 1 normal, 2 hard; the character order inside blocks is NOT confirmed):')
            if ($m -gt 27) { $out.Add(('    [27] PROGRESSION_KILL_MOMS_HEART_WITH_ISAAC = {0}' -f $vals[27])) } else { $out.Add('    [27] not readable (chunk 2 too short)') }
            foreach ($blk in @(@('Mother block, ids 423 to 456', 423), @('Beast block, ids 457 to 490', 457))) {
                $lo = $blk[1]
                $out.Add('    ' + $blk[0] + ':')
                if ($m -gt $lo + 33) {
                    $ids = New-Object System.Collections.Generic.List[int]; $vs = New-Object System.Collections.Generic.List[int]
                    for ($k = 0; $k -lt 34; $k++) { $ids.Add($lo + $k); $vs.Add($vals[$lo + $k]) }
                    AddPairs $out $ids $vs
                } else {
                    $out.Add("      not readable (chunk 2 has $m entries)")
                }
            }
        }
    } catch { $out.Add("  ERROR: $($_.Exception.Message)") }
    try {
        if ($by.ContainsKey(3)) {
            $d = $by[3].data
            $m = [int][Math]::Floor($d.Length / 4); $nz = 0
            for ($i = 0; $i -lt $m; $i++) { if ((I32 $d (4 * $i)) -ne 0) { $nz++ } }
            $out.Add('')
            $out.Add(('chunk 3 (4-byte counters): {0} readable, {1} non-zero (see the hex above)' -f $m, $nz))
        }
    } catch { $out.Add("  ERROR chunk 3: $($_.Exception.Message)") }
    return , $out
}

function BuildSynthetic {
    $ms = New-Object System.IO.MemoryStream
    $bw = New-Object System.IO.BinaryWriter($ms)
    $bw.Write([System.Text.Encoding]::ASCII.GetBytes($Magic))
    $bw.Write([uint32]3735928559)
    $ach = New-Object byte[] 40; $ach[1] = 1; $ach[7] = 1
    $bw.Write([uint32]1); $bw.Write([uint32]40); $bw.Write([uint32]40); $bw.Write($ach)
    $bw.Write([uint32]2); $bw.Write([uint32]2000); $bw.Write([uint32]500)
    for ($i = 0; $i -lt 500; $i++) { if ($i -eq 27) { $bw.Write([int32]2) } elseif ($i -eq 5) { $bw.Write([int32]-3) } else { $bw.Write([int32]0) } }
    $col = New-Object byte[] 10; $col[3] = 1
    $bw.Write([uint32]4); $bw.Write([uint32]10); $bw.Write([uint32]10); $bw.Write($col)
    $bw.Flush()
    return , $ms.ToArray()
}

function SelfTestRun {
    $script:fail = 0
    function Check($ok, $msg) { if ($ok) { Write-Host "ok: $msg" } else { Write-Host "FAIL: $msg"; $script:fail++ } }
    $b = [byte[]](0x01, 0x02, 0x00, 0x00, 0xFE, 0xFF, 0xFF, 0xFF, 0x41, 0x42, 0x43, 0x44, 0x45, 0x46, 0x00)
    Check ((U32 $b 0) -eq 513) 'U32 little-endian'
    Check ((I32 $b 4) -eq -2) 'I32 signed'
    Check (((MaskedCells ([byte[]](0x41, 0x42, 0x43, 0x44, 0x45, 0x46, 0x00))) -join ' ') -eq '** ** ** ** ** ** 00') 'MaskedCells masks 6 printable bytes'
    Check (((MaskedCells ([byte[]](0x41, 0x42, 0x00))) -join ' ') -eq '41 42 00') 'MaskedCells keeps short runs'
    Check ((Width 2) -eq 4 -and (Width 4) -eq 1 -and (Width 9) -eq 0) 'Width'
    $lines = (DumpSave 'synthetic.dat' (BuildSynthetic)) -join "`n"
    Check ($lines.Contains('header: "ISAACNGSAVE09R  " OK')) 'synthetic: header'
    Check ($lines.Contains('stored checksum (bytes 16 to 19): 0xdeadbeef')) 'synthetic: checksum shown'
    Check ($lines.Contains('id=2 offset=72 size=2000 count=500 entries_at=84 bytes_used=2000')) 'synthetic: chunk 2 row'
    Check ($lines.Contains('end of file reached cleanly')) 'synthetic: clean end'
    Check ($lines.Contains('entries: 40, unlocked: 2')) 'synthetic: achievements'
    Check ($lines.Contains('[27] PROGRESSION_KILL_MOMS_HEART_WITH_ISAAC = 2')) 'synthetic: mark 27'
    Check ($lines.Contains('5:-3')) 'synthetic: negative counter'
    Check ($lines.Contains('500 declared, 500 readable') -and $lines.Contains('491: yes')) 'synthetic: counter count'
    Check ($lines.Contains('entries: 10, seen: 1')) 'synthetic: collection'
    $cut = (DumpSave 'cut.dat' (Sub (BuildSynthetic) 0 100)) -join "`n"
    Check ($cut.Contains('CUT SHORT')) 'cut short is flagged'
    $tiny = (DumpSave 'tiny.dat' ([byte[]](1, 2, 3))) -join "`n"
    Check ($tiny.Contains('shorter than the 20-byte header')) 'tiny file'
    if ($script:fail -eq 0) { Write-Host 'self-test passed' } else { Write-Host "self-test FAILED: $($script:fail)"; exit 1 }
}

if ($SelfTest) { SelfTestRun; exit 0 }

if (-not $Path) {
    Write-Host 'Usage: powershell -ExecutionPolicy Bypass -File dump_save.ps1 <path to the COPY of the save, or a folder holding copies>'
    exit 2
}

$here = $PSScriptRoot
if (-not $here) { $here = (Get-Location).Path }
$outPath = Join-Path $here 'save_dump.txt'

$files = @()
if (Test-Path -LiteralPath $Path -PathType Container) {
    $files = @(Get-ChildItem -LiteralPath $Path -File | Where-Object { $_.Name -like '*persistentgamedata*.dat' } | Sort-Object Name | ForEach-Object { $_.FullName })
} else {
    $files = @($Path)
}

$all = New-Object System.Collections.Generic.List[string]
$all.Add('Schoolbag E0 save dump')
$all.Add('')
if ($files.Count -eq 0) { $all.Add('no *persistentgamedata*.dat file found in that folder') }
foreach ($f in $files) {
    $leaf = Split-Path -Leaf $f
    try {
        if ((Resolve-Path -LiteralPath $f).Path -eq $outPath) { throw 'that is the output file' }
        $bytes = [System.IO.File]::ReadAllBytes($f)
        foreach ($line in (DumpSave $leaf $bytes)) { $all.Add($line) }
    } catch {
        $all.Add("=== $leaf ===")
        $all.Add('ERROR reading or dumping the file: ' + $_.Exception.Message.Replace($f, $leaf))
    }
    $all.Add('')
}
[System.IO.File]::WriteAllLines($outPath, $all.ToArray(), [System.Text.Encoding]::ASCII)
Write-Host "wrote $outPath"
