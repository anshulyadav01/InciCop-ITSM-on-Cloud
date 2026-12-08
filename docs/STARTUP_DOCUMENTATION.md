# Startup Documentation

Quick-reference guide for starting all **InciCop** services locally in the correct dependency order.

---

## 1. Prerequisites

Ensure the following are installed locally:
- **Java 21** (`C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot`)
- **Apache Maven 3.9+**
- **Node.js 20+** and **npm**
- **MySQL 8** (`MySQL80` service on `localhost:3306`)
- **RabbitMQ** (`RabbitMQ` service on `localhost:5672`)
- Local `E:\InciCop\.env` configured from [`.env.example`](file:///e:/InciCop/.env.example)

---

## 2. Backend Terminal Environment Setup

Before running any Spring Boot service (`Orders 3–6`), run this once in that PowerShell terminal to select Java 21 and load `.env` variables:

```powershell
cd E:\InciCop
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]+?)=(.*)$') {
        [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
    }
}
```

---

## 3. Startup Order, URLs/Ports & Commands

| Order | Service / Component | Port & URL | Command to Run (PowerShell) |
| --- | --- | --- | --- |
| **1** | **MySQL 8** *(Windows Service)* | `localhost:3306` | `net start MySQL80` *(skip if already running)* |
| **2** | **RabbitMQ** *(Windows Service)* | `localhost:5672` (AMQP)<br>`http://localhost:15672` (Management UI) | `net start RabbitMQ` *(skip if already running)* |
| **3** | **Identity Service** | `8081`<br>`http://localhost:8081/actuator/health` | `mvn -pl identity-service spring-boot:run` |
| **4** | **Incident Service** | `8082`<br>`http://localhost:8082/actuator/health` | `mvn -pl incident-service spring-boot:run` |
| **5** | **Notification Service** | `8083`<br>`http://localhost:8083/actuator/health` | `mvn -pl notification-service spring-boot:run` |
| **6** | **API Gateway** | `8080`<br>`http://localhost:8080/actuator/health` | `mvn -pl api-gateway spring-boot:run` |
| **7** | **React Frontend** | `5173`<br>`http://localhost:5173` *(Open in browser)* | `cd E:\InciCop\frontend; npm.cmd run dev` |

---

## 4. Verifying & Stopping

- **Open the Application**: Visit `http://localhost:5173` in your browser. All frontend API calls route through the API Gateway at `http://localhost:8080`.
- **Verify Services**: Check each `/actuator/health` URL above returns `{"status":"UP"}`.
- **Stop Services**: Press `Ctrl + C` in each running terminal (in reverse order: Frontend &rarr; API Gateway &rarr; Microservices).
