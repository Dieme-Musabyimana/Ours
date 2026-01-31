package page;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class GeminiService {
    // Your API Key
    private static final String API_KEY = "AIzaSyCyYcsjCtwWKk0pK-HK3tPOHJQa6GCI-Gc";

    // Updated to the stable 2026 Gemini 3 Flash model
    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3-flash-preview:generateContent?key=" + API_KEY;

    public String askGemini(String prompt) {
        try {
            // 1. Build the JSON structure safely using Gson objects
            // This prevents the "quote-inside-quote" error from Question 3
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

            // 2. Convert the Object to a String for the HTTP request
            String finalJson = new Gson().toJson(jsonBody);

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(URL))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(finalJson))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            // 3. Check for API errors (like 404 or 400)
            if (response.statusCode() != 200) {
                System.out.println("API Error: " + response.body());
                return "Error";
            }

            // 4. Parse the successful response
            JsonObject jsonResponse = new Gson().fromJson(response.body(), JsonObject.class);
            return jsonResponse.getAsJsonArray("candidates")
                    .get(0).getAsJsonObject()
                    .getAsJsonObject("content")
                    .getAsJsonArray("parts")
                    .get(0).getAsJsonObject()
                    .get("text").getAsString().trim();

        } catch (Exception e) {
            System.err.println("Critical failure in GeminiService:");
            e.printStackTrace();
            return "Error";
        }
    }
}