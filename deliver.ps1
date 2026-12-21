<#
 deliver.ps1 - automates the git/GitHub/TDD/evidence part of the Online Exam System deliverables.

 Run from inside the online-exam-system folder (the one containing pom.xml):
     powershell -ExecutionPolicy Bypass -File .\deliver.ps1

 Options:
     -RepoName <name>   GitHub repository name (default: online-exam-system)
     -Private           create the repo as private (default: public)
     -NoPause           never stop to wait for manual screenshots
#>
param(
    [string]$RepoName = 'online-exam-system',
    [switch]$Private,
    [switch]$NoPause
)

$ErrorActionPreference = 'Continue'
$ProjectRoot = (Get-Location).Path
$EvidenceDir = Join-Path (Split-Path $ProjectRoot -Parent) 'online-exam-evidence'
New-Item -ItemType Directory -Force $EvidenceDir | Out-Null

# ---------------------------------------------------------------- helpers
function Say([string]$msg) { Write-Host ''; Write-Host ('=== ' + $msg + ' ===') -ForegroundColor Cyan }
function Fail([string]$msg) { Write-Host ('ERROR: ' + $msg) -ForegroundColor Red; exit 1 }

function Run-Git {
    & git @args
    if ($LASTEXITCODE -ne 0) { Fail ('git ' + ($args -join ' ') + ' failed') }
}

function Commit-Paths([string[]]$Paths, [string]$Message) {
    foreach ($p in $Paths) { if (-not (Test-Path $p)) { Fail ('Missing path: ' + $p) } }
    Run-Git add -- @Paths
    Run-Git commit -m $Message
}

function Merge-Pr([string]$Branch, [string]$Title, [string]$Body) {
    & gh pr create --base main --head $Branch --title $Title --body $Body
    if ($LASTEXITCODE -ne 0) { Fail 'Pull request creation failed' }
    & gh pr merge $Branch --merge
    if ($LASTEXITCODE -ne 0) { Fail 'Pull request merge failed' }
    Run-Git checkout main
    Run-Git pull origin main
}

function Ship-Branch([string]$Branch, [string[]]$Paths, [string]$Message, [string]$Body) {
    Say ('Branch ' + $Branch)
    Run-Git checkout main
    Run-Git checkout -b $Branch
    Commit-Paths $Paths $Message
    Run-Git push -u origin $Branch
    Merge-Pr $Branch $Message $Body
}

function Run-Mvn([string[]]$Goals, [string]$LogName, [bool]$ExpectPass) {
    Say ('mvn ' + ($Goals -join ' '))
    $log = Join-Path $EvidenceDir $LogName
    & mvn -B @Goals 2>&1 | Tee-Object -FilePath $log
    $code = $LASTEXITCODE
    if ($ExpectPass -and $code -ne 0) { Fail ('Maven failed unexpectedly. See ' + $log) }
    if ((-not $ExpectPass) -and $code -eq 0) { Write-Host 'WARNING: expected a failing build (RED) but it passed.' -ForegroundColor Yellow }
    if ((-not $ExpectPass) -and $code -ne 0) { Write-Host 'RED confirmed: build/test failed as expected.' -ForegroundColor Yellow }
}

function Shot([string]$name) {
    try {
        Add-Type -AssemblyName System.Windows.Forms, System.Drawing
        $b = [System.Windows.Forms.Screen]::PrimaryScreen.Bounds
        $bmp = New-Object System.Drawing.Bitmap $b.Width, $b.Height
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        $g.CopyFromScreen($b.Location, [System.Drawing.Point]::Empty, $b.Size)
        $path = Join-Path $EvidenceDir ($name + '.png')
        $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose()
        $bmp.Dispose()
        Write-Host ('Screenshot saved: ' + $path)
    } catch {
        Write-Host 'Automatic screenshot skipped (take it manually with Win+Shift+S).'
    }
}

function Pause-Shot([string]$msg, [string]$url) {
    if ($url) { Start-Process $url }
    if ($NoPause) { return }
    Read-Host ($msg + ' Then press Enter to continue') | Out-Null
}

function Wait-Ci([string]$Branch, [string]$LogName) {
    $sha = (& git rev-parse HEAD).Trim()
    $run = $null
    for ($i = 0; $i -lt 20 -and -not $run; $i++) {
        Start-Sleep -Seconds 3
        $json = & gh run list --branch $Branch --limit 10 --json databaseId, headSha
        if ($LASTEXITCODE -eq 0 -and $json) {
            $runs = ($json -join "`n") | ConvertFrom-Json
            $run = $runs | Where-Object { $_.headSha -eq $sha } | Select-Object -First 1
        }
    }
    if (-not $run) { Write-Host 'No CI run found for this commit (is GitHub Actions enabled?).'; return }
    & gh run watch $run.databaseId --interval 5
    $log = Join-Path $EvidenceDir $LogName
    & gh run view $run.databaseId | Tee-Object -FilePath $log
}

function Read-Lf([string]$path) {
    return ([System.IO.File]::ReadAllText((Resolve-Path $path).Path)).Replace("`r`n", "`n")
}

function Write-Lf([string]$path, [string]$text) {
    [System.IO.File]::WriteAllText((Resolve-Path $path).Path, $text, (New-Object System.Text.UTF8Encoding($false)))
}

$TestFile = 'src\test\java\com\exam\result\ResultServiceTest.java'
$SvcFile = 'src\main\java\com\exam\result\ResultService.java'

function Add-Test([string]$code) {
    $t = Read-Lf $TestFile
    $i = $t.LastIndexOf('}')
    $t = $t.Substring(0, $i).TrimEnd() + "`n`n" + $code.Replace("`r`n", "`n").TrimEnd() + "`n}`n"
    Write-Lf $TestFile $t
}

function Swap-Code([string]$old, [string]$new) {
    $t = Read-Lf $SvcFile
    if (-not $t.Contains($old)) { Fail 'Could not find the expected code in ResultService.java' }
    Write-Lf $SvcFile ($t.Replace($old, $new))
}

function Commit-Src([string]$Message) {
    Run-Git add src
    Run-Git commit -m $Message
}

# ---------------------------------------------------------------- preflight
Say 'Preflight checks'
if (-not (Test-Path 'pom.xml')) { Fail 'pom.xml not found. Run this script from inside the online-exam-system folder.' }
foreach ($tool in @('git', 'java', 'mvn')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { Fail ($tool + ' is not installed or not on PATH.') }
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Write-Host 'GitHub CLI (gh) not found. Installing with winget...'
    & winget install --id GitHub.cli -e --accept-source-agreements --accept-package-agreements
    Fail 'GitHub CLI installed. CLOSE this terminal, open a new one, and run the script again.'
}
try { Add-Type -TypeDefinition 'using System.Runtime.InteropServices; public class DpiFix { [DllImport("user32.dll")] public static extern bool SetProcessDPIAware(); }'; [DpiFix]::SetProcessDPIAware() | Out-Null } catch { }

$gitName = (& git config --global user.name)
$gitMail = (& git config --global user.email)
if (-not $gitName) { $n = Read-Host 'Your full name for git commits'; Run-Git config --global user.name $n }
if (-not $gitMail) { $m = Read-Host 'Your email for git commits (use your GitHub email)'; Run-Git config --global user.email $m }

& gh auth status 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Logging in to GitHub (a browser window will open)...'
    & gh auth login --web --git-protocol https
    if ($LASTEXITCODE -ne 0) { Fail 'GitHub login failed.' }
}
& gh auth setup-git

# ---------------------------------------------------------------- repository
Say 'Initialise repository and first commit'
if (-not (Test-Path '.git')) { Run-Git init }
Run-Git config --local core.autocrlf false
Run-Git branch -M main
& git rev-parse --verify HEAD 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    Commit-Paths @('pom.xml', '.gitignore') 'chore: initial Maven project setup with JUnit 5'
}
& git remote get-url origin 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    $vis = '--public'
    if ($Private) { $vis = '--private' }
    & gh repo create $RepoName $vis --source=. --remote=origin --push
    if ($LASTEXITCODE -ne 0) { Fail 'Could not create the GitHub repository.' }
}
$repoJson = (& gh repo view --json url) -join "`n"
$RepoUrl = ($repoJson | ConvertFrom-Json).url
Write-Host ('Repository: ' + $RepoUrl) -ForegroundColor Green

# ---------------------------------------------------------------- six feature branches
Ship-Branch 'feature/ci-pipeline' @('.github/workflows/maven-ci.yml') `
    'ci: add GitHub Actions build, test and package workflow' `
    'Adds the Maven CI workflow: compile, test, package, upload surefire reports.'

Ship-Branch 'feature/student-module' @('src/main/java/com/exam/common', 'src/main/java/com/exam/student') `
    'feat(student): add Student, StudentService and custom exceptions' `
    'Student management module and the shared custom exception hierarchy.'

Ship-Branch 'feature/exam-module' @('src/main/java/com/exam/exam', 'src/test/java/com/exam/TestFixtures.java', 'src/test/java/com/exam/exam') `
    'feat(exam): add Exam, Question and deadline checking with injectable Clock' `
    'Examination management with deadline checks and ExamServiceTest.'

Ship-Branch 'feature/submission-module' @(
    'src/main/java/com/exam/submission/Submission.java',
    'src/main/java/com/exam/submission/SubmissionRegistry.java',
    'src/main/java/com/exam/submission/SubmissionQueue.java',
    'src/main/java/com/exam/submission/SubmissionService.java',
    'src/test/java/com/exam/submission/SubmissionServiceTest.java',
    'src/test/java/com/exam/submission/ConcurrentDuplicateSubmissionTest.java') `
    'feat(submission): lock-based duplicate prevention and bounded submission queue' `
    'Producer side: validation, ReentrantLock duplicate prevention, bounded BlockingQueue, plus tests.'

Ship-Branch 'feature/result-module' @('src/main/java/com/exam/result', 'src/test/java/com/exam/result') `
    'feat(result): semaphore-limited evaluator, grading and result storage' `
    'Result generation: GradeCalculator, Semaphore-limited evaluator, ResultService and tests.'

Ship-Branch 'feature/async-processing' @(
    'src/main/java/com/exam/submission/SubmissionProcessor.java',
    'src/main/java/com/exam/ExamApplication.java',
    'src/test/java/com/exam/submission/SubmissionProcessorTest.java') `
    'feat(processing): producer-consumer processor with CompletableFuture evaluation' `
    'Consumer pool plus CompletableFuture evaluation chain, demo application and end-to-end test.'

& git status --short
Run-Mvn @('clean', 'test') 'baseline-mvn-clean-test.txt' $true

# ---------------------------------------------------------------- TDD: averagePercentage
$M1 = (@'
    public double averagePercentage(String examId) {
        return results.values().iterator().next().percentage();
    }
'@).Replace("`r`n", "`n").TrimEnd()

$M2 = (@'
    public double averagePercentage(String examId) {
        double sum = 0;
        int count = 0;
        for (Result result : results.values()) {
            if (result.examId().equals(examId)) {
                sum += result.percentage();
                count++;
            }
        }
        return sum / count;
    }
'@).Replace("`r`n", "`n").TrimEnd()

$M3 = (@'
    public double averagePercentage(String examId) {
        double sum = 0;
        int count = 0;
        for (Result result : results.values()) {
            if (result.examId().equals(examId)) {
                sum += result.percentage();
                count++;
            }
        }
        if (count == 0) {
            return 0;
        }
        return sum / count;
    }
'@).Replace("`r`n", "`n").TrimEnd()

$M4 = (@'
    public double averagePercentage(String examId) {
        return results.values().stream()
                .filter(result -> result.examId().equals(examId))
                .mapToDouble(Result::percentage)
                .average()
                .orElse(0);
    }
'@).Replace("`r`n", "`n").TrimEnd()

$T1 = @'
    @Test
    void averagePercentageOfSingleResultIsThatResultsPercentage() {
        service.save(service.buildResult(TestFixtures.openExam(), "S1", 8));
        assertEquals(80.0, service.averagePercentage("EX1"));
    }
'@
$T2 = @'
    @Test
    void averagePercentageOfTwoResultsIsTheirMean() {
        service.save(service.buildResult(TestFixtures.openExam(), "S1", 10));
        service.save(service.buildResult(TestFixtures.openExam(), "S2", 6));
        assertEquals(80.0, service.averagePercentage("EX1"));
    }
'@
$T3 = @'
    @Test
    void averagePercentageIsZeroWhenExamHasNoResults() {
        assertEquals(0.0, service.averagePercentage("EX1"));
    }
'@

Say 'TDD branch: feature/average-score-tdd'
$TddBranch = 'feature/average-score-tdd'
Run-Git checkout main
Run-Git checkout -b $TddBranch

# Cycle 1 - RED
Add-Test $T1
Run-Mvn @('test') 'tdd-1-red.txt' $false
Shot 'tdd-1-red'
Commit-Src 'test(red): add failing test for average percentage'
Run-Git push -u origin $TddBranch
Say 'Waiting for the RED CI run (this proves the pipeline catches failures)'
Wait-Ci $TddBranch 'ci-red-run.txt'
Pause-Shot 'Screenshot the FAILED run on the Actions page.' ($RepoUrl + '/actions')

# Cycle 1 - GREEN
Swap-Code '    public int count() {' ($M1 + "`n`n" + '    public int count() {')
Run-Mvn @('test') 'tdd-1-green.txt' $true
Commit-Src 'feat(green): minimal averagePercentage'

# Cycle 2 - RED / GREEN
Add-Test $T2
Run-Mvn @('test') 'tdd-2-red.txt' $false
Shot 'tdd-2-red'
Commit-Src 'test(red): average of two results'
Swap-Code $M1 $M2
Run-Mvn @('test') 'tdd-2-green.txt' $true
Commit-Src 'feat(green): compute mean percentage for an exam'

# Cycle 3 - RED / GREEN
Add-Test $T3
Run-Mvn @('test') 'tdd-3-red.txt' $false
Shot 'tdd-3-red'
Commit-Src 'test(red): no results should average to zero'
Swap-Code $M2 $M3
Run-Mvn @('test') 'tdd-3-green.txt' $true
Commit-Src 'feat(green): return zero when exam has no results'

# REFACTOR
Swap-Code $M3 $M4
Run-Mvn @('clean', 'package') 'tdd-4-refactor-package.txt' $true
Shot 'tdd-4-refactor-green'
Commit-Src 'refactor: simplify averagePercentage with streams'
Run-Git push
Say 'Waiting for the GREEN CI run'
Wait-Ci $TddBranch 'ci-green-run.txt'
Merge-Pr $TddBranch 'feat: average percentage per exam (TDD)' 'Developed with red-green-refactor: 3 red/green cycles and a stream refactor.'
Pause-Shot 'Screenshot the SUCCESSFUL run on the Actions page (expand the steps).' ($RepoUrl + '/actions')

# ---------------------------------------------------------------- SonarQube for IDE demo (needs your screenshots)
Say 'SonarQube for IDE demo'
$sonarFile = 'src\main\java\com\exam\student\StudentService.java'
$orig = Read-Lf $sonarFile
$mod = $orig.Replace("    public int count() {`n        return students.size();", "    public int count() {`n        int unusedValue = 10;`n        return students.size();")
if ($mod -eq $orig) {
    Write-Host 'Could not inject the demo issue automatically; add "int unusedValue = 10;" inside count() yourself.' -ForegroundColor Yellow
} else {
    Write-Lf $sonarFile $mod
}
if (Get-Command code -ErrorAction SilentlyContinue) { & code $sonarFile }
Pause-Shot 'In VS Code open View > Problems (Ctrl+Shift+M), wait for SonarQube to flag the unused variable, then take the BEFORE screenshot (Win+Shift+S).' ''
Run-Git checkout -- $sonarFile
Pause-Shot 'The issue has been removed. Take the AFTER screenshot of the clean Problems panel.' ''
& git status --short

# ---------------------------------------------------------------- README
$readme = @'
# AI-Based Online Examination System

Small-scale Java/Maven examination system demonstrating clean modular design,
concurrency, TDD and CI/CD.

## Modules
- `student` - student registration
- `exam` - exams, questions, deadlines (injectable Clock)
- `submission` - validation, duplicate prevention (ReentrantLock), bounded queue, consumers
- `result` - simulated AI evaluator (Semaphore), grading, result storage

## Concurrency design
Students (producers) -> SubmissionQueue (BlockingQueue) -> consumer pool ->
CompletableFuture chain on an evaluation pool -> ResultService.

## Build, test, run
    mvn clean package
    java -cp target/classes com.exam.ExamApplication

## CI
GitHub Actions (.github/workflows/maven-ci.yml) compiles, tests and packages on every push.
'@
Say 'Branch docs/readme'
Run-Git checkout main
Run-Git checkout -b docs/readme
[System.IO.File]::WriteAllText((Join-Path $ProjectRoot 'README.md'), $readme.Replace("`r`n", "`n") + "`n", (New-Object System.Text.UTF8Encoding($false)))
Commit-Paths @('README.md') 'docs: add README with module overview and run instructions'
Run-Git push -u origin docs/readme
Merge-Pr 'docs/readme' 'docs: add README with module overview and run instructions' 'Module overview, concurrency design and run instructions.'

# ---------------------------------------------------------------- final evidence
Say 'Final build, demo run and packaging'
Run-Mvn @('clean', 'package') 'FINAL-mvn-clean-package.txt' $true
Shot 'final-mvn-clean-package'
Copy-Item 'target\surefire-reports' (Join-Path $EvidenceDir 'surefire-reports') -Recurse -Force

Say 'Concurrent submission demo'
& java -cp target/classes com.exam.ExamApplication 2>&1 | Tee-Object -FilePath (Join-Path $EvidenceDir 'demo-output.txt')
Shot 'demo-output'

Copy-Item '.github\workflows\maven-ci.yml' (Join-Path $EvidenceDir 'maven-ci.yml') -Force
& git log --oneline --graph --all | Tee-Object -FilePath (Join-Path $EvidenceDir 'git-log-graph.txt')
Shot 'git-log-graph'
Compress-Archive -Path 'src', 'pom.xml', '.github', 'README.md' -DestinationPath (Join-Path $EvidenceDir 'online-exam-system.zip') -Force

Say 'DONE'
Write-Host ('GitHub repository : ' + $RepoUrl) -ForegroundColor Green
Write-Host ('Evidence folder   : ' + $EvidenceDir) -ForegroundColor Green
Write-Host ''
Write-Host 'Inside the evidence folder you now have:'
Write-Host '  online-exam-system.zip      -> deliverable 1 (Maven project)'
Write-Host '  FINAL-mvn-clean-package.txt, surefire-reports\, *.png -> deliverable 3 (JUnit results)'
Write-Host '  maven-ci.yml, ci-red-run.txt, ci-green-run.txt         -> deliverable 4 (workflow, pipeline)'
Write-Host '  demo-output.txt / demo-output.png                      -> deliverable 5 (concurrency demo)'
Write-Host '  tdd-*.txt / tdd-*.png, git-log-graph.txt               -> red-green-refactor and git history'
Write-Host 'Still manual: your own Actions-page and SonarQube screenshots (the script paused for them).'
Start-Process $EvidenceDir
