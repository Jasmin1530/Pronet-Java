@echo off
echo Compiling...
javac --module-path "C:\javafx-sdk-25.0.1\lib" --add-modules javafx.controls,javafx.fxml -cp ".;mysql-connector-j-9.2.0/mysql-connector-j-9.2.0.jar" IUserService.java UserServiceImpl.java RMIServer.java ProNetApp.java ChatServer.java ClientHandler.java ChatClient.java

if %errorlevel% neq 0 (
    echo Compilation failed!
    pause
    exit /b
)

echo Starting RMI Server...
start "ProNet RMI Server" java -cp ".;mysql-connector-j-9.2.0/mysql-connector-j-9.2.0.jar" RMIServer

echo Starting Chat Server...
start "Chat Server" java -cp ".;mysql-connector-j-9.2.0/mysql-connector-j-9.2.0.jar" ChatServer

timeout /t 2 >nul

echo Starting Client 1...
start "ProNet Client 1" java --module-path "C:\javafx-sdk-25.0.1\lib" --add-modules javafx.controls,javafx.fxml -cp ".;mysql-connector-j-9.2.0/mysql-connector-j-9.2.0.jar" ProNetApp

echo Starting Client 2...
start "ProNet Client 2" java --module-path "C:\javafx-sdk-25.0.1\lib" --add-modules javafx.controls,javafx.fxml -cp ".;mysql-connector-j-9.2.0/mysql-connector-j-9.2.0.jar" ProNetApp

echo Done! Run Client 3 manually if needed.
