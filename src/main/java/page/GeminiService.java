package page;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class GeminiService {
    // TIP: Go to AI Studio and generate a NEW key if the 400 error persists..
    private static final String API_KEY = "AIzaSyDn7tbqUMvWrSJMzUcQTpNWRJZ_7HV1fnk";
    private static final String URL = "https://generativelanguage.googleapis.com/v1/models/gemini-2.5-flash:generateContent?key=" + API_KEY;    public String askGemini(String prompt) {
        int maxRetries = 3;
        int retryDelayMs = 15000; // Wait 15 seconds if quota is hit

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                JsonObject jsonBody = new JsonObject();
                JsonArray contents = new JsonArray();
                JsonObject contentObj = new JsonObject();
                JsonArray parts = new JsonArray();
                JsonObject partObj = new JsonObject();
                partObj.addProperty("text", prompt);
                parts.add(partObj);
                contentObj.add("parts", parts);
                contents.add(contentObj);
                jsonBody.add("contents", contents);

                String finalJson = new Gson().toJson(jsonBody);
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(URL))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(finalJson))
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonObject jsonResponse = new Gson().fromJson(response.body(), JsonObject.class);
                    return jsonResponse.getAsJsonArray("candidates")
                            .get(0).getAsJsonObject()
                            .getAsJsonObject("content")
                            .getAsJsonArray("parts")
                            .get(0).getAsJsonObject()
                            .get("text").getAsString().trim();
                }

                if (response.statusCode() == 429) {
                    System.out.println("⚠️ Quota hit. Attempt " + attempt + " - Waiting " + (retryDelayMs/1000) + "s to retry...");
                    Thread.sleep(retryDelayMs);
                    continue; // Try the loop again
                }

                System.out.println("API Error: " + response.body());
                return "Error";

            } catch (Exception e) {
                System.err.println("Failure in GeminiService: " + e.getMessage());
            }
        }
        return "Error";
    }
}