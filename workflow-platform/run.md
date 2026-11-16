.\mvnw --% -pl platform-core -DskipTests spring-boot:run -Dspring-boot.run.profiles=dev
.\mvnw --% -pl platform-core -Dmaven.test.skip=true spring-boot:run -Dspring-boot.run.profiles=dev

**Build sdk và deloy lên Nexus:**
mvn clean deploy -pl platform-sdk,platform-sdk-spring -am

**Build lại compose sau khi deloy:**
docker compose build --no-cache
docker compose up -d

**Lấy log container, 10 phút gần đây:**
docker compose logs --no-color --timestamps --since 10m > logs-all.txt

**Key webhook**

t2grThhVj25Ur2llWL01mm7iwHU5jjbpWk3ZeNPXtLHPhb9J864oRKYk5lG6NhXO

Client ID: 9ac160d0-0dc6-4e12-8c42-588c7aeb0fda

API Key:  a32f207e-e277-4af0-bbec-0693928aa29a

Checksum Key: 5ad7a9a8630aa93084bcbfd425afa307a3a6b22b5810b8dbc057c091f599fefe

https://wqfdq95n-8080.asse.devtunnels.ms/api/v1/hooks/15cb13ed-5418-4fb0-bdf7-92c09338f51a/shQ3j6nKJB887ZtZ9dLNWNF7UQ0Ihcei


Bật lỗi cho fraude service (chế độ test): curl.exe -X POST "http://localhost:8082/api/test/poison?mode=AMOUNT_AS_STRING"

jvqa cglf bxrg usmm
