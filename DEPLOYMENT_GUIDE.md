# 🚀 COMPLETE DEPLOYMENT GUIDE

## 📦 Server Java - Status: ✅ READY

All files generated in `/home/daniel/java_server/`:

```
├── pom.xml                           (Maven configuration)
├── Dockerfile                        (Container image)
├── docker-compose.yml                (Multi-container orchestration)
├── application.yml                   (Spring Boot config)
├── ROS2_MODIFICATIONS.md             (What to change in robot)
├── README.md                         (Server documentation)
├── test_api.sh                       (API test script)
├── setup.sh                          (Initial setup)
├── src/main/java/com/delivery/
│   ├── DeliveryServerApplication.java
│   ├── entity/Order.java
│   ├── repository/OrderRepository.java
│   ├── dto/
│   │   ├── DeliveryLocationRequest.java
│   │   └── OrderResponse.java
│   ├── service/
│   │   ├── DeliveryService.java
│   │   └── ROS2BridgeService.java
│   └── controller/DeliveryController.java
└── src/main/resources/
    └── application.yml
```

---

## 🚀 STARTING THE SERVER

### Option 1: Maven (Recommended for Development)

```bash
cd /home/daniel/java_server

# First time only - download dependencies
./setup.sh

# Or manual build
mvn clean package

# Run
java -jar target/delivery-server-1.0.0.jar
```

**Output:**
```
🚀 Delivery Server started successfully
📍 API available at http://localhost:8080
📊 Database: delivery_orders.db
```

### Option 2: Docker Compose (Production-like)

```bash
cd /home/daniel/java_server
docker-compose up -d

# Logs
docker-compose logs -f delivery-server

# Stop
docker-compose down
```

---

## 🤖 ROBOT SIDE - What You Need To Do

File: `~/ros2_ws/src/human_follower/human_follower/follower_node.py`

**Read the detailed guide:** `/home/daniel/java_server/ROS2_MODIFICATIONS.md`

### Quick Summary of Changes:

1. ✅ Add subscriber to `/target_location` (from server)
2. ✅ Add publisher to `/robot_status` (to server)
3. ✅ New states: `DELIVERY_APPROACH`, `DELIVERY_WAITING`, `RETURN_TO_BASE`
4. ✅ Logic: Move to (x, y) when commanded, return to (0, 0) when done

**Estimated Time:** 30-45 minutes

---

## 🧪 TESTING WORKFLOW

### Step 1: Start Server

```bash
# Terminal 1
cd /home/daniel/java_server
java -jar target/delivery-server-1.0.0.jar
```

### Step 2: Start Robot (after modifications)

```bash
# Terminal 2
cd ~/ros2_ws
source install/setup.bash
ros2 run human_follower human_follower
```

### Step 3: Test via API

```bash
# Terminal 3
cd /home/daniel/java_server

# Make executable and run tests
./test_api.sh
```

**Expected Flow:**
```
1. POST /api/delivery/location
   ↓
   Server publishes /target_location → (5.5, 3.2)
   ↓
   Robot transitions to DELIVERY_APPROACH
   ↓
   Robot moves to (5.5, 3.2)
   ↓
2. POST /api/delivery/status SHOPPING_DONE
   ↓
   Server publishes /target_location → (0, 0)
   ↓
   Robot transitions to RETURN_TO_BASE
   ↓
   Robot returns to charging station
```

---

## 📡 API QUICK REFERENCE

### Health Check
```bash
curl http://localhost:8080/api/delivery/health
```

### Send Delivery Location
```bash
curl -X POST http://localhost:8080/api/delivery/location \
  -H "Content-Type: application/json" \
  -d '{
    "phoneId": "phone_001",
    "targetX": 5.5,
    "targetY": 3.2
  }'
```

### Mark Shopping Done
```bash
curl -X POST "http://localhost:8080/api/delivery/status?phoneId=phone_001&status=SHOPPING_DONE"
```

---

## 📊 DATABASE

### Inspect Orders

```bash
# SQLite CLI (if installed)
sqlite3 delivery_orders.db

# Inside sqlite3:
sqlite> SELECT * FROM orders;
sqlite> .schema orders
```

### Via Java (alternative)

Add a GET endpoint to see orders (optional):

```bash
curl http://localhost:8080/api/delivery/orders
```

---

## 🔧 TROUBLESHOOTING

### Server won't start
```bash
# Check ports
netstat -tlnp | grep 8080

# Check logs
cat logs/delivery-server.log
```

### ROS2 topics not appearing
```bash
# List all topics
ros2 topic list

# Check if /target_location exists
ros2 topic echo /target_location
```

### Database locked
```bash
# Delete old database
rm delivery_orders.db

# Restart server (recreates DB)
java -jar target/delivery-server-1.0.0.jar
```

---

## 📝 NEXT STEPS

1. **TODAY:**
   - [ ] Build Java server: `mvn clean package`
   - [ ] Test with: `./test_api.sh`
   - [ ] Review ROS2_MODIFICATIONS.md

2. **TOMORROW:**
   - [ ] Modify `follower_node.py` (v11)
   - [ ] Source code changes (add subscriber, publisher, states)
   - [ ] Test integration locally

3. **INTEGRATION:**
   - [ ] Run server + robot simultaneously
   - [ ] Test complete workflow
   - [ ] Add error handling for edge cases

---

## 📞 SUPPORT

### File Structure Issues
```bash
ls -la /home/daniel/java_server/src/main/java/com/delivery/
```

### Maven Issues
```bash
mvn -v
mvn dependency:tree | head -20
```

### ROS2 Issues
```bash
source ~/ros2_ws/install/setup.bash
ros2 doctor
```

---

**Status:** ✅ Server ready, awaiting robot modifications

**Questions?** Review `ROS2_MODIFICATIONS.md` for step-by-step robot changes.

