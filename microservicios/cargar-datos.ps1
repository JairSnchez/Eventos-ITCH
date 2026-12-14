# Carga datos de prueba (usuarios, inscripciones, asistencia y constancia) usando la API.
# Uso, con el sistema ya levantado (docker compose up -d):
#   powershell -ExecutionPolicy Bypass -File cargar-datos.ps1
# Las contraseñas de aquí son solo para la demostración local.
param([string]$Url = 'http://localhost:8090', [string]$Clave = 'Prueba12345')
$ErrorActionPreference = 'Stop'

function Invoke-Api($Ruta, $Cuerpo, $Token, $Metodo = 'Post') {
    $p = @{ Uri = "$Url$Ruta"; Method = $Metodo; ContentType = 'application/json; charset=utf-8' }
    if ($Cuerpo) { $p.Body = [Text.Encoding]::UTF8.GetBytes(($Cuerpo | ConvertTo-Json)) }
    if ($Token) { $p.Headers = @{ Authorization = "Bearer $Token" } }
    Invoke-RestMethod @p
}
function Get-Token($Usuario, $Password) { (Invoke-Api '/api/auth/login' @{ username = $Usuario; password = $Password }).token }

$linea = Get-Content (Join-Path $PSScriptRoot '.env') | Where-Object { $_ -like 'ADMIN_PASSWORD=*' } | Select-Object -First 1
$admin = Get-Token 'admin' ($linea -split '=', 2)[1].Trim()

if ((Invoke-Api '/api/usuarios' $null $admin 'Get') | Where-Object { $_.username -eq 'laura' }) {
    Write-Host 'Los datos de prueba ya estaban cargados.'; return
}

$ids = @{}
foreach ($c in @(@('laura', 'Laura Méndez (demo)', 'ESTUDIANTE'), @('diego', 'Diego Salas (demo)', 'ESTUDIANTE'), @('carmen', 'Carmen Ríos (demo)', 'DOCENTE'))) {
    $ids[$c[0]] = (Invoke-Api '/api/auth/registro' @{ nombre = $c[1]; correo = "$($c[0])@example.com"; username = $c[0]; password = $Clave; rol = $c[2] }).id
}
$null = Invoke-Api "/api/usuarios/$($ids.carmen)" @{ nombre = 'Carmen Ríos (demo)'; correo = 'carmen@example.com'; rol = 'ORGANIZADOR'; activo = $true } $admin 'Put'

$laura = Get-Token 'laura' $Clave
$diego = Get-Token 'diego' $Clave
$carmen = Get-Token 'carmen' $Clave

$hoy = Get-Date -Format 'yyyy-MM-dd'
$evento = Invoke-Api '/api/eventos' @{ titulo = 'Taller de Spring Boot'; descripcion = 'Construcción de microservicios'; idCategoria = 1; idEspacio = 1; fechaInicio = $hoy; fechaFin = $hoy; horaInicio = '00:00'; horaFin = '23:59'; cupo = 80 } $carmen
$inscripcion = Invoke-Api '/api/inscripciones' @{ idEvento = $evento.id } $laura
$null = Invoke-Api '/api/inscripciones' @{ idEvento = $evento.id } $diego
$null = Invoke-Api '/api/inscripciones' @{ idEvento = 1 } $laura
$null = Invoke-Api '/api/asistencias' @{ codigo = $inscripcion.codigo } $carmen
$null = Invoke-Api '/api/constancias' @{ idInscripcion = $inscripcion.id } $laura

Write-Host 'Listo: 3 usuarios, 1 evento, 3 inscripciones, 1 asistencia y 1 constancia.'
Write-Host "Usuarios: laura y diego (estudiantes), carmen (organizador). Contraseña: $Clave"
