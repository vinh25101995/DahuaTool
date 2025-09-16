@echo off
REM Đi tới thư mục project (sửa đúng đường dẫn của bạn)
cd /d D:\Code\DahuaTool

REM Lặp từ 0 đến 15
for /L %%i in (7,1,30) do (
    echo ===============================
    echo Running with start=%%i
    echo ===============================
  echo Running with start=%%i
  java -jar target\DahuaTool-1.0-SNAPSHOT-shaded.jar %%i
 )

pause