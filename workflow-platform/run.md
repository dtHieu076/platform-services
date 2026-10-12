.\mvnw --% -pl platform-core -DskipTests spring-boot:run -Dspring-boot.run.profiles=dev

- **Build sdk và deloy lên Nexus:**
  mvn clean deploy -pl platform-sdk,platform-sdk-spring -am
- **Build lại compose sau khi deloy:**
  docker compose build --no-cache
  docker compose up -d
- **Lấy log container, 10 phút gần đây:**
  docker compose logs --no-color --timestamps --since 10m > logs-all.txt
