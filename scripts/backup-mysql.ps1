param(
    [string]$Destino = (Join-Path (Split-Path -Parent $PSScriptRoot) "backups"),
    [int]$DiasRetencion = 7,
    [string]$Contenedor = "ferrek27-db"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $Destino | Out-Null

$marca = Get-Date -Format "yyyyMMdd-HHmmss"
$archivo = Join-Path $Destino "ferrek27-$marca.sql.gz"
$temporal = "/tmp/ferrek27-backup-$marca.sql.gz"

Write-Host "Generando respaldo de ferrek27 en $archivo ..."
$comando = 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --routines --triggers ferrek27 | gzip > ' + $temporal
docker exec $Contenedor sh -c $comando
if ($LASTEXITCODE -ne 0) {
    throw "mysqldump fallo con codigo $LASTEXITCODE"
}

docker cp "${Contenedor}:$temporal" $archivo
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo copiar el respaldo desde el contenedor"
}
docker exec $Contenedor rm -f $temporal | Out-Null

$tamano = (Get-Item $archivo).Length
Write-Host "Respaldo listo: $archivo ($([math]::Round($tamano / 1KB, 1)) KB)"

$limite = (Get-Date).AddDays(-$DiasRetencion)
Get-ChildItem $Destino -Filter "ferrek27-*.sql.gz" |
    Where-Object { $_.LastWriteTime -lt $limite } |
    ForEach-Object {
        Write-Host "Eliminando respaldo antiguo: $($_.Name)"
        Remove-Item $_.FullName -Force
    }

Write-Host ""
Write-Host "Restauracion (detiene escrituras, usar con cuidado):"
Write-Host '  gunzip -c ferrek27-*.sql.gz | docker exec -i ferrek27-db sh -c ''MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot ferrek27'''
Write-Host "Guarda los respaldos cifrados en reposo (por ejemplo BitLocker o un volumen cifrado)."
