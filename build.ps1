$ErrorActionPreference = "Stop"

$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$LocalToolchain = Join-Path (Split-Path -Parent $ProjectDir) ".toolchain"

# Resolve JDK
$JavaHome = $env:JAVA_HOME
if (-not $JavaHome -or -not (Test-Path (Join-Path $JavaHome "bin\javac.exe"))) {
    $LocalJdk = Get-ChildItem (Join-Path $LocalToolchain "jdk") -Directory -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
    if ($LocalJdk) { $JavaHome = $LocalJdk }
}
if (-not $JavaHome -or -not (Test-Path (Join-Path $JavaHome "bin\javac.exe"))) {
    throw "JDK 17+ not found. Please set JAVA_HOME."
}

# Resolve Android SDK
$SdkRoot = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $LocalToolchain "sdk" }
if (-not (Test-Path $SdkRoot)) {
    throw "Android SDK not found. Please set ANDROID_HOME."
}

$BuildTools = Join-Path $SdkRoot "build-tools\35.0.0"
$AndroidJar = Join-Path $SdkRoot "platforms\android-35\android.jar"
$R8Jar = Join-Path $SdkRoot "cmdline-tools\latest\lib\r8.jar"
if (-not (Test-Path $BuildTools)) { throw "Missing build-tools 35.0.0 at $BuildTools" }
if (-not (Test-Path $AndroidJar)) { throw "Missing android-35 platform at $AndroidJar" }
if (-not (Test-Path $R8Jar)) { throw "Missing r8.jar at $R8Jar (install cmdline-tools;latest)" }

$Javac = Join-Path $JavaHome "bin\javac.exe"
$Java = Join-Path $JavaHome "bin\java.exe"
$Keytool = Join-Path $JavaHome "bin\keytool.exe"
$Aapt2 = Join-Path $BuildTools "aapt2.exe"
$Zipalign = Join-Path $BuildTools "zipalign.exe"
$Apksigner = Join-Path $BuildTools "apksigner.bat"

$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome\bin;$env:PATH"

$OutDir = Join-Path $ProjectDir "build"
$DistDir = Join-Path $ProjectDir "dist"
if (Test-Path $OutDir) { Remove-Item -Recurse -Force $OutDir }
New-Item -ItemType Directory -Force -Path "$OutDir\compiled", "$OutDir\gen", "$OutDir\classes", "$OutDir\dex", $DistDir | Out-Null

$Manifest = Join-Path $ProjectDir "app\src\main\AndroidManifest.xml"
$ResDir = Join-Path $ProjectDir "app\src\main\res"
$SrcDir = Join-Path $ProjectDir "app\src\main\java"
$ProguardRules = Join-Path $ProjectDir "proguard-rules.pro"

Write-Host "[1/6] Compiling resources with aapt2..."
& $Aapt2 compile --dir $ResDir -o "$OutDir\compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/6] Linking resources and generating R.java..."
& $Aapt2 link `
    -o "$OutDir\base.apk" `
    -I $AndroidJar `
    --manifest $Manifest `
    --java "$OutDir\gen" `
    --min-sdk-version 26 `
    --target-sdk-version 35 `
    --auto-add-overlay `
    "$OutDir\compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/6] Compiling Java sources..."
$JavaFiles = @()
$JavaFiles += Get-ChildItem -Path $SrcDir -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
$JavaFiles += Get-ChildItem -Path "$OutDir\gen" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
& $Javac -encoding UTF-8 --release 11 -Xlint:deprecation -classpath $AndroidJar -d "$OutDir\classes" $JavaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/6] Shrinking & optimizing bytecode with R8..."
$ClassFiles = Get-ChildItem -Path "$OutDir\classes" -Recurse -Filter "*.class" | Select-Object -ExpandProperty FullName
& $Java -cp $R8Jar com.android.tools.r8.R8 `
    --release `
    --min-api 26 `
    --lib $AndroidJar `
    --output "$OutDir\dex" `
    --pg-conf $ProguardRules `
    $ClassFiles
if ($LASTEXITCODE -ne 0) { throw "R8 failed" }

Write-Host "[5/6] Packaging & optimizing APK..."
Copy-Item "$OutDir\base.apk" "$OutDir\unaligned.apk" -Force
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$OutDir\unaligned.apk", [System.IO.Compression.ZipArchiveMode]::Update)
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$OutDir\dex\classes.dex", "classes.dex", [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
$zip.Dispose()

& $Aapt2 optimize `
    --collapse-resource-names `
    --shorten-resource-paths `
    -o "$OutDir\optimized.apk" `
    "$OutDir\unaligned.apk"
if ($LASTEXITCODE -ne 0) { throw "aapt2 optimize failed" }

& $Zipalign -f -p 4 "$OutDir\optimized.apk" "$OutDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] Signing APK (v2 + v3)..."
if ($env:KEYSTORE_PATH) {
    $Keystore = $env:KEYSTORE_PATH
    $KeyAlias = if ($env:KEY_ALIAS) { $env:KEY_ALIAS } else { "wishlist" }
    $StorePass = $env:KEYSTORE_PASS
    $KeyPass = if ($env:KEY_PASS) { $env:KEY_PASS } else { $StorePass }
    if (-not (Test-Path $Keystore)) { throw "KEYSTORE_PATH not found: $Keystore" }
    if (-not $StorePass) { throw "Please set KEYSTORE_PASS environment variable." }
} else {
    $Keystore = Join-Path $ProjectDir "debug.keystore"
    $KeyAlias = "androiddebugkey"
    $StorePass = "android"
    $KeyPass = "android"
    if (-not (Test-Path $Keystore)) {
        Write-Host "No KEYSTORE_PATH set; generating local debug.keystore (gitignored)..."
        & $Keytool -genkeypair `
            -keystore $Keystore `
            -alias $KeyAlias `
            -keyalg RSA -keysize 2048 -validity 10000 `
            -storepass $StorePass -keypass $KeyPass `
            -dname "CN=Android Debug,O=Android,C=US" | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
    }
}

$FinalApk = Join-Path $DistDir "Wishlist.apk"
& $Apksigner sign `
    --ks $Keystore `
    --ks-key-alias $KeyAlias `
    --ks-pass "pass:$StorePass" `
    --key-pass "pass:$KeyPass" `
    --v1-signing-enabled false `
    --v2-signing-enabled true `
    --v3-signing-enabled true `
    --out $FinalApk `
    "$OutDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

& $Apksigner verify --verbose $FinalApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

$size = (Get-Item $FinalApk).Length
Write-Host ""
Write-Host ("SUCCESS: {0} -> {1:N0} bytes ({2:N2} KB)" -f $FinalApk, $size, ($size / 1024.0))
