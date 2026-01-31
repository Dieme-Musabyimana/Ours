import com.microsoft.playwright.*;
import com.microsoft.playwright.options.SelectOption;
import page.GeminiService;
import java.nio.file.Paths;
import java.util.List;

public class doQuiz {
    public static void main(String[] args) {
        try (Playwright playwright = Playwright.create()) {
            // slowMo: 1000ms helps you watch the AI's selection process
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                    .setHeadless(false)
                    .setSlowMo(1000));

            Page page = browser.newPage();
            GeminiService ai = new GeminiService();

            try {
                // 1. Login
                page.navigate("https://www.iwacusoft.com/index");
                page.locator("input[placeholder*='Phone']").fill("0786862261");
                page.locator("input[placeholder*='PIN']").fill("12345");
                page.click("//button[contains(., 'Log in')] | //div[@role='button'][contains(., 'Log in')]");

                // 2. Navigation
                page.waitForTimeout(2000);
                page.click("li[class='mk-premium'] div[class='text-container']");
                page.click(".btn.btn-success.btn-lg.rounded-pill.shadow.px-5");

                // 3. Quiz Setup
                page.selectOption("#subcategory-3", new SelectOption().setIndex(2));
                page.selectOption("#mySelect", new SelectOption().setValue("5"));
                page.click("//a[contains(@onclick, \"selectLevel('advanced')\")]");
                page.click("//button[contains(text(), 'START')]");

                // 4. THE IFRAME HANDLER (Critical Fix)
                // This tells Playwright to look inside the quiz container
                FrameLocator quizFrame = page.frameLocator("#iframeId");

                for (int i = 1; i <= 5; i++) {
                    // Wait for the question element to be attached
                    quizFrame.locator("#qTitle").waitFor();

                    // Anti-Glitch: Wait until "Loading question..." disappears
                    while (quizFrame.locator("#qTitle").innerText().contains("Loading")) {
                        page.waitForTimeout(500);
                    }

                    String questionText = quizFrame.locator("#qTitle").innerText();
                    List<String> optionsList = quizFrame.locator(".opt .txt").allInnerTexts();
                    String optionsString = String.join(", ", optionsList);

                    System.out.println("--- Question " + i + " ---");
                    System.out.println("Question: " + questionText);
                    System.out.println("Options: " + optionsString);

                    // 5. Ask Gemini
                    String prompt = "Provide ONLY the exact text of the correct choice from these options: "
                            + optionsString + ". Question: " + questionText;
                    String bestAnswer = ai.askGemini(prompt);

                    System.out.println("AI Selection: [" + bestAnswer + "]");

                    // 6. Selection & Submission
                    if (!bestAnswer.equals("Error")) {
                        // Find the specific button that contains the AI's answer text
                        Locator targetOption = quizFrame.locator(".opt").filter(new Locator.FilterOptions().setHasText(bestAnswer)).first();

                        if (targetOption.isVisible()) {
                            targetOption.click();
                            System.out.println("Action: Selected " + bestAnswer);

                            // Click Submit (inside the frame)
                            quizFrame.locator("button:has-text('Submit'), .btn:has-text('Submit')").first().click();
                        } else {
                            System.out.println("Warning: Could not find option button for " + bestAnswer);
                        }
                    } else {
                        System.out.println("Skipping click because AI returned an error.");
                    }

                    page.waitForTimeout(2000); // Small pause between questions
                }

            } catch (Exception e) {
                // If it fails, save a screenshot so we can see why
                page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get("error.png")));
                System.err.println("Bot stopped. Check error.png.");
                e.printStackTrace();
            }

            System.out.println("Process Complete.");
            page.waitForTimeout(5000);
            browser.close();
        }
    }
}