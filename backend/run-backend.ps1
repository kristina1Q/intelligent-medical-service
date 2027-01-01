param(
    [string]$Profile = "",
    [switch]$Rebuild
)

$mavenHome = "C:\Program Files\Maven\apache-maven-3.9.16"
$backendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$jarPath = Join-Path $backendDir "target\intelligent-medical-service-1.0.0.jar"

if ($Rebuild -or -not (Test-Path $jarPath)) {
    Write-Host "Building Spring Boot application JAR..." -ForegroundColor Cyan
    java "-Dmaven.home=$mavenHome" `
         "-Dclassworlds.conf=$mavenHome\bin\m2.conf" `
         "-Dmaven.multiModuleProjectDirectory=$backendDir" `
         -cp "$mavenHome\boot\plexus-classworlds-2.11.0.jar" `
         org.codehaus.plexus.classworlds.launcher.Launcher `
         -f "$backendDir\pom.xml" -DskipTests package
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}

$jvmArgs = @("-Dfile.encoding=UTF-8", "-jar", $jarPath)
if ($Profile -ne "") {
    $jvmArgs += "--spring.profiles.active=$Profile"
}

Write-Host "Starting ZhiPeiYi Backend Server..." -ForegroundColor Green
& java @jvmArgs
