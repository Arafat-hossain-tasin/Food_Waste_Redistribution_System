$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not $env:ADMIN_PASSWORD) {
    $secret = Read-Host 'Choose admin password (at least 12 characters, saved only in this process)' -AsSecureString
    $env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
}
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    mvn -f backend/pom.xml spring-boot:run
} elseif (Test-Path tools/apache-maven-3.9.11/bin/mvn.cmd) {
    & tools/apache-maven-3.9.11/bin/mvn.cmd -f backend/pom.xml "-Dmaven.repo.local=$PSScriptRoot/tools/m2" spring-boot:run
} else {
    throw 'Install Maven 3.6.3+ and Java 21, then run this script again.'
}
