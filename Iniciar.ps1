$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$repo = 'https://repo.maven.apache.org/maven2/'
$archivos = @(
    'redis/clients/jedis/5.2.0/jedis-5.2.0.jar',
    'org/apache/commons/commons-pool2/2.12.0/commons-pool2-2.12.0.jar',
    'org/slf4j/slf4j-api/1.7.36/slf4j-api-1.7.36.jar',
    'org/json/json/20240303/json-20240303.jar',
    'com/google/code/gson/gson/2.11.0/gson-2.11.0.jar',
    'com/github/codemonstur/embedded-redis/1.4.3/embedded-redis-1.4.3.jar'
)
Get-Command java -ErrorAction Stop | Out-Null
$destino = New-Item -ItemType Directory -Force .demo-libs
foreach ($ruta in $archivos) {
    $jar = Join-Path $destino.FullName (Split-Path $ruta -Leaf)
    if (!(Test-Path $jar)) {
        Write-Host "Descargando $(Split-Path $ruta -Leaf)..."
        Invoke-WebRequest -UseBasicParsing ($repo + $ruta) -OutFile "$jar.part"
        Move-Item -LiteralPath "$jar.part" -Destination $jar
    }
}
java -cp ".demo-libs/*" src/main/java/demo/Catalogo.java
exit $LASTEXITCODE
