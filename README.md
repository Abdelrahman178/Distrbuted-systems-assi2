# On-Demand Home Services Marketplace

## Architecture

| Service | Tech | Port | DB |
|---|---|---|---|
| user-service | Jakarta EE (WildFly) + EJBs | 8080 | H2 `~/userdb` |
| service-offer-service | Spring Boot | 8081 | H2 `~/serviceofferdb` |
| booking-service | Spring Boot + RabbitMQ | 8082 | H2 `~/bookingdb` |
| notification-service | Spring Boot + RabbitMQ | 8083 | H2 `~/notificationdb` |

## EJB Usage (user-service)
- `UserServiceBean` — **Stateless** EJB: handles all user CRUD, login, wallet operations
- `AdminStatsBean` — **Singleton** EJB with `@Startup`: seeds default admin on boot, provides stats

## Prerequisites

1. **Java 11+**
2. **Maven 3.6+**
3. **WildFly 26.x** — [Download](https://www.wildfly.org/downloads/)
4. **RabbitMQ** — [Download](https://www.rabbitmq.com/download.html) or run via Docker:
   ```
   docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
   ```

---

## Step-by-Step Setup

### 1. Start RabbitMQ
```
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```
Or start your local RabbitMQ installation. Default credentials: `guest/guest`

---

### 2. Configure WildFly for user-service

#### a. Add H2 datasource to WildFly

Edit `<WILDFLY_HOME>/standalone/configuration/standalone.xml`.

Find the `<datasources>` section and add:

```xml
<datasource jndi-name="java:jboss/datasources/UserDS" pool-name="UserDS" enabled="true" use-java-context="true">
    <connection-url>jdbc:h2:~/userdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE</connection-url>
    <driver>h2</driver>
    <security>
        <user-name>sa</user-name>
        <password>sa</password>
    </security>
</datasource>
```

H2 is already bundled with WildFly, so no extra driver needed.

#### b. Build and deploy user-service

```
cd user-service
mvn clean package
copy target\user-service.war <WILDFLY_HOME>\standalone\deployments\
```

#### c. Start WildFly

```
<WILDFLY_HOME>\bin\standalone.bat
```

user-service will be available at: `http://localhost:8080/user-service/api`

---

### 3. Start service-offer-service

```
cd service-offer-service
mvn spring-boot:run
```

Available at: `http://localhost:8081/api`

---

### 4. Start booking-service

```
cd booking-service
mvn spring-boot:run
```

Available at: `http://localhost:8082/api`

---

### 5. Start notification-service

```
cd notification-service
mvn spring-boot:run
```

Available at: `http://localhost:8083/api`

---

## Default Admin Credentials

The `AdminStatsBean` Singleton EJB seeds a default admin on first startup:
- Username: `admin`
- Password: `admin123`

Login via: `POST http://localhost:8080/user-service/api/users/login`

---

## API Reference

### user-service (port 8080)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users/register/customer` | Register customer with `{username, password, initialBalance}` |
| POST | `/api/users/register/provider` | Register provider with `{username, password, professionType}` |
| POST | `/api/users/login` | Login with `{username, password}` |
| GET | `/api/users` | Admin: list all users |
| GET | `/api/users/{id}` | Get user by ID |
| GET | `/api/users/{id}/wallet` | Get customer wallet balance |
| POST | `/api/users/{id}/wallet/add` | Add funds `{amount}` |
| POST | `/api/users/{id}/wallet/deduct` | Deduct funds (internal) |
| POST | `/api/users/{id}/wallet/refund` | Refund funds (internal) |
| GET | `/api/users/admin/stats` | Admin stats (Singleton EJB) |

### service-offer-service (port 8081)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/categories` | List all categories |
| POST | `/api/categories` | Admin: add category `{name, description}` |
| POST | `/api/offers` | Provider: create offer `{providerId, providerUsername, category, price, availableDate, description}` |
| GET | `/api/offers` | List all active offers |
| GET | `/api/offers/category/{name}` | Browse offers by category |
| GET | `/api/offers/{id}` | Get offer by ID |
| PUT | `/api/offers/{id}` | Provider: update offer `{price, availableDate, description}` |
| GET | `/api/offers/provider/{id}` | Provider: view own offers |
| GET | `/api/offers/provider/{id}/completed` | Provider: view completed services |
| PATCH | `/api/offers/{id}/status` | Internal: update offer status |

### booking-service (port 8082)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/bookings` | Customer: book a service `{customerId, offerId}` — returns 202 Accepted |
| GET | `/api/bookings` | Admin: all bookings (transaction history) |
| GET | `/api/bookings/{id}` | Get booking by ID |
| GET | `/api/bookings/customer/{id}` | Customer: booking history |
| GET | `/api/bookings/provider/{id}` | Provider: received bookings |

### notification-service (port 8083)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/notifications` | All notifications |
| GET | `/api/notifications/customer/{id}` | Customer notifications |
| GET | `/api/notifications/provider/{id}` | Provider notifications |
| GET | `/api/notifications/{id}` | Get notification by ID |
| PATCH | `/api/notifications/{id}/read` | Mark notification as read |

---

## Example Flow

1. Admin adds category: `POST /api/categories` `{"name":"Plumbing","description":"Plumbing services"}`
2. Provider registers: `POST /api/users/register/provider` `{"username":"john_plumber","password":"pass","professionType":"Plumber"}`
3. Provider creates offer: `POST /api/offers` `{"providerId":2,"providerUsername":"john_plumber","category":"Plumbing","price":80,"availableDate":"2026-06-01","description":"Pipe repair"}`
4. Customer registers: `POST /api/users/register/customer` `{"username":"alice","password":"pass","initialBalance":200}`
5. Customer browses: `GET /api/offers/category/Plumbing`
6. Customer books: `POST /api/bookings` `{"customerId":3,"offerId":1}` → 202 Accepted
7. RabbitMQ processes: verifies balance → deducts $80 → confirms booking → sends notifications
8. Customer checks notifications: `GET /api/notifications/customer/3`
9. Provider checks notifications: `GET /api/notifications/provider/2`
10. Admin views all transactions: `GET /api/bookings`
