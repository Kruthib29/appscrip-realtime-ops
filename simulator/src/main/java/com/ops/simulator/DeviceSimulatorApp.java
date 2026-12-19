package com.ops.simulator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

public class DeviceSimulatorApp {
    private static final String BLR_01 = "sensor-blr-01";
    private static final String BLR_02 = "sensor-blr-02";
    private static final String HYD_01 = "gateway-hyd-01";
    private static final List<String> DEVICES = List.of(BLR_01, BLR_02, HYD_01);
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String baseUrl = System.getenv().getOrDefault("OPS_BASE_URL", "http://localhost:8080").replaceAll("/+$", "");
    private List<DeviceReading> previousBatch = List.of();

    // Timestamps are ISO-8601 strings, as expected by the backend.
    private record DeviceReading(String eventId, String deviceId, String eventType,
                                 String deviceTimestamp, Map<String, Object> payload) {}

    public static void main(String[] args) throws Exception {
        DeviceSimulatorApp app = new DeviceSimulatorApp();
        if (Arrays.asList(args).contains("--demo")) {
            app.demo();
        } else if (args.length > 0) {
            System.out.println("Usage: DeviceSimulatorApp [--demo]");
        } else {
            app.menu();
        }
    }

    private void menu() throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in));
        while (true) {
            System.out.println("""
                
                Fleet Device Simulator
                1. Normal fleet telemetry
                2. Offline buffering and burst replay
                3. Duplicate event retry
                4. High-temperature spike
                5. Malformed payload
                0. Exit
                """);
            System.out.print("Choose an option: ");
            String choice = input.readLine();
            if (choice == null || choice.trim().equals("0")) return;
            try {
                switch (choice.trim()) {
                    case "1" -> normalUntilEnter(input);
                    case "2" -> offlineBurst();
                    case "3" -> retryPrevious();
                    case "4" -> temperatureSpike();
                    case "5" -> malformedPayload();
                    default -> System.out.println("Choose a number from 0 to 5.");
                }
            } catch (IOException e) {
                System.err.println("Request failed: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private DeviceReading reading(String device, Instant timestamp, double temperature) {
        int battery = ThreadLocalRandom.current().nextInt(75, 101);
        return new DeviceReading(UUID.randomUUID().toString(), device, "READING",
            timestamp.toString(), Map.of("temperature", temperature, "battery", battery));
    }

    private List<DeviceReading> normalBatch() {
        List<DeviceReading> batch = new ArrayList<>();
        for (String device : DEVICES) {
            double temperature = ThreadLocalRandom.current().nextInt(240, 361) / 10.0;
            batch.add(reading(device, Instant.now(), temperature));
        }
        return batch;
    }

    private void normalUntilEnter(BufferedReader input) throws IOException, InterruptedException {
        AtomicBoolean running = new AtomicBoolean(true);
        Thread sender = new Thread(() -> {
            try {
                while (running.get()) {
                    sendBatch(normalBatch());
                    Thread.sleep(2000);
                }
            } catch (IOException e) {
                System.err.println("Telemetry stopped: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                running.set(false);
            }
        }, "normal-telemetry");
        System.out.println("Sending every 2 seconds. Press Enter to stop.");
        sender.start();
        input.readLine();
        running.set(false);
        sender.interrupt();
        sender.join();
    }

    private void offlineBurst() throws IOException, InterruptedException {
        System.out.println("Registering sensor-blr-02 before disconnecting.");
        sendBatch(List.of(reading(BLR_02, Instant.now(), 30.0)));
        List<DeviceReading> buffer = new ArrayList<>();
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        System.out.println("Network offline for 15 seconds. Buffering locally in memory.");
        while (System.nanoTime() < deadline) {
            buffer.add(reading(BLR_02, Instant.now(), 30.0));
            long remainingMillis = Math.max(1, (deadline - System.nanoTime()) / 1_000_000);
            Thread.sleep(Math.min(2000, remainingMillis));
        }
        // This reading arrives last even though its timestamp is older.
        buffer.add(reading(BLR_02, Instant.now().minusSeconds(30), 29.5));
        System.out.println("Reconnected. Flushing " + buffer.size() + " readings, including one delayed reading.");
        sendBatch(buffer);
    }

    private void retryPrevious() throws IOException, InterruptedException {
        if (previousBatch.isEmpty()) {
            System.out.println("Send a batch first, then retry it.");
            return;
        }
        System.out.println("Resending the exact previous batch with the same event IDs.");
        sendBatch(previousBatch);
    }

    private void temperatureSpike() throws IOException, InterruptedException {
        JsonNode before = activeTemperatureIncidents();
        long previousCount = before.size() == 1 ? before.get(0).path("occurrenceCount").asLong() : 0;
        List<DeviceReading> spike = new ArrayList<>();
        for (int i = 0; i < 5; i++) spike.add(reading(BLR_01, Instant.now(), 92.5));
        System.out.println("Sending five temperature readings at 92.5.");
        sendBatch(spike);
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            JsonNode incidents = activeTemperatureIncidents();
            if (incidents.size() == 1) {
                JsonNode incident = incidents.get(0);
                long count = incident.path("occurrenceCount").asLong();
                if (count >= previousCount + 5) {
                    System.out.println("Verified one active temperature incident: id=" + incident.path("id")
                        + ", status=" + incident.path("status").asText() + ", occurrenceCount=" + count
                        + " (increased by " + (count - previousCount) + ").");
                    return;
                }
            }
            Thread.sleep(500);
        }
        throw new IOException("Could not verify the incident count within 15 seconds. Check the dashboard and rule status.");
    }

    private JsonNode activeTemperatureIncidents() throws IOException, InterruptedException {
        JsonNode snapshot = request("GET", "/api/v1/dashboard/snapshot", null);
        List<JsonNode> matches = new ArrayList<>();
        for (JsonNode incident : snapshot.path("incidents")) {
            String status = incident.path("status").asText();
            if (BLR_01.equals(incident.path("deviceId").asText())
                    && "High Temperature Alert".equals(incident.path("ruleName").asText())
                    && ("OPEN".equals(status) || "ACKNOWLEDGED".equals(status))) matches.add(incident);
        }
        return json.valueToTree(matches);
    }

    private void malformedPayload() throws IOException, InterruptedException {
        HttpResponse<String> response = rawRequest("POST", "/api/v1/events/batch", "[{\"eventId\":");
        System.out.println("Malformed payload response: HTTP " + response.statusCode());
        if (response.statusCode() != 400) throw new IOException("Expected HTTP 400 for broken JSON.");
        System.out.println("Expected rejection received. Check Ingestion Errors in the dashboard.");
    }

    private void sendBatch(List<DeviceReading> batch) throws IOException, InterruptedException {
        JsonNode result = request("POST", "/api/v1/events/batch", json.writeValueAsString(batch));
        previousBatch = List.copyOf(batch);
        System.out.println("Batch response: accepted=" + result.path("acceptedCount").asInt()
            + ", duplicates=" + result.path("duplicateCount").asInt());
    }

    private JsonNode request(String method, String path, String body) throws IOException, InterruptedException {
        HttpResponse<String> response = rawRequest(method, path, body);
        if (response.statusCode() < 200 || response.statusCode() >= 300)
            throw new IOException("HTTP " + response.statusCode() + ": " + response.body());
        return json.readTree(response.body());
    }

    private HttpResponse<String> rawRequest(String method, String path, String body)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(15));
        if (body == null) builder.GET();
        else builder.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void demo() throws IOException, InterruptedException {
        System.out.println("Fleet Operations Demo — backend: " + baseUrl);
        System.out.println("\n1. Normal fleet telemetry");
        for (int i = 0; i < 3; i++) {
            sendBatch(normalBatch());
            if (i < 2) Thread.sleep(2000);
        }
        System.out.println("\n2. Offline buffering and burst replay");
        offlineBurst();
        System.out.println("\n3. Duplicate retry");
        retryPrevious();
        System.out.println("\n4. High-temperature spike and incident deduplication");
        temperatureSpike();
        System.out.println("\n5. Malformed payload");
        malformedPayload();
        System.out.println("\nDemo complete. Review the dashboard for events, incidents and audit logs.");
    }
}
