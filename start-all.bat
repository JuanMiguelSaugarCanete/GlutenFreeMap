@echo off
docker info >nul 2>&1
if errorlevel 1 (
  echo Docker Desktop no esta disponible. Inicialo e intentalo de nuevo.
  exit /b 1
)
docker compose up --build -d
if errorlevel 1 exit /b 1
echo.
echo Gateway:  http://localhost:8080
echo Eureka:   http://localhost:8761
echo Keycloak: http://localhost:8180  ^(admin/admin^)
echo MinIO:    http://localhost:9001  ^(minioadmin/minioadmin^)

pause